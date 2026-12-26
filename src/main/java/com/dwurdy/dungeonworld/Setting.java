package com.dwurdy.dungeonworld;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * One server setting as {@code /dungeonworld config} sees it. The list is read from the config files' own
 * definitions, so a new setting shows up in the command without any extra work.
 */
public final class Setting {
    public static final String MESSAGES = "messages";
    private static final String GENERAL = "general";
    private static final Map<String, Setting> ALL = new LinkedHashMap<>();

    static {
        collect("", DungeonSettings.SPEC, DungeonSettings.SPEC.getValues());
        collect("reset.", WeeklyReset.SPEC, WeeklyReset.SPEC.getValues());
        collect(MESSAGES + ".", Texts.SPEC, Texts.SPEC.getValues());
    }

    private final String key;
    private final ForgeConfigSpec spec;
    private final ForgeConfigSpec.ConfigValue<Object> value;

    private Setting(String key, ForgeConfigSpec spec, ForgeConfigSpec.ConfigValue<Object> value) {
        this.key = key;
        this.spec = spec;
        this.value = value;
    }

    @SuppressWarnings("unchecked")
    private static void collect(String prefix, ForgeConfigSpec spec, UnmodifiableConfig values) {
        // Settings of a section first, then the sections inside it.
        values.valueMap().forEach((name, entry) -> {
            if (entry instanceof ForgeConfigSpec.ConfigValue<?> value) {
                ALL.put((prefix + name).toLowerCase(Locale.ROOT), new Setting(prefix + name, spec, (ForgeConfigSpec.ConfigValue<Object>) value));
            }
        });
        values.valueMap().forEach((name, entry) -> {
            if (entry instanceof UnmodifiableConfig section) {
                collect(prefix + name + ".", spec, section);
            }
        });
    }

    public static Collection<Setting> all() {
        return ALL.values();
    }

    /** Upper and lower case don't matter. */
    public static Setting find(String key) {
        return ALL.get(key.toLowerCase(Locale.ROOT));
    }

    public String key() {
        return key;
    }

    public String group() {
        int dot = key.indexOf('.');
        return dot < 0 ? GENERAL : key.substring(0, dot);
    }

    public boolean isMessage() {
        return group().equals(MESSAGES);
    }

    /** Settings that make the server run commands; changing them takes the level those commands run with. */
    public boolean runsCommands() {
        return group().equals("commands");
    }

    public String description() {
        return Objects.requireNonNullElse(rule().getComment(), "").strip();
    }

    private ForgeConfigSpec.ValueSpec rule() {
        return spec.getSpec().get(value.getPath());
    }

    public Object get() {
        return value.get();
    }

    public Object getDefault() {
        return value.getDefault();
    }

    public boolean changed() {
        return !Objects.equals(get(), getDefault());
    }

    public boolean isList() {
        return getDefault() instanceof List<?>;
    }

    private boolean isColor() {
        return getDefault() instanceof String text && DungeonSettings.isColor(text);
    }

    private boolean isIds() {
        return isList() && (group().equals("blocks") || group().equals("structures") || group().equals("biomes"));
    }

    /** Language key suffix that says when a change is felt. */
    public String applies() {
        return "config.applies_" + switch (group()) {
            case "relics" -> "reload";
            case "biomes" -> "restart";
            case "structures" -> "chunks";
            default -> switch (key) {
                case "runSeconds" -> "run";
                case "mobs.healthPercent" -> "mobs";
                case "reset.keepBackups" -> "reset";
                default -> "now";
            };
        };
    }

    /** The values worth suggesting. */
    public List<String> choices() {
        if (getDefault() instanceof Boolean) {
            return List.of("true", "false");
        }
        if (getDefault() instanceof Enum<?> choice) {
            return List.of(choice.getDeclaringClass().getEnumConstants()).stream().map(Object::toString).toList();
        }
        return isList() || isMessage() ? List.of() : List.of(String.valueOf(get()));
    }

    /** What this setting takes, for error messages. */
    public Component type() {
        Object range = rule().getRange();
        if (range != null) {
            // The class is private in Forge, but its text is "1 ~ 5".
            String[] ends = range.toString().split(" ~ ");
            return Texts.of("config.type_range", ends[0], ends[1]);
        }
        if (getDefault() instanceof Enum<?>) {
            return Texts.of("config.type_choice", String.join(", ", choices()));
        }
        if (isIds()) {
            return Texts.of("config.type_id");
        }
        return Texts.of(getDefault() instanceof Boolean ? "config.type_boolean" : isColor() ? "config.type_color"
            : isList() && listOf(getDefault()).stream().anyMatch(Integer.class::isInstance) ? "config.type_integer" : "config.type_text");
    }

    /** The text as a value of this setting (or an entry of its list), or null if it does not fit. */
    public Object parse(String text) {
        try {
            if (isList()) {
                Object entry = text;
                if (listOf(getDefault()).stream().anyMatch(Integer.class::isInstance)) {
                    entry = Integer.valueOf(text);
                }
                return (!isIds() || IdList.valid(text)) && !text.isBlank() && rule().test(List.of(entry)) ? entry : null;
            }
            Object parsed = text;
            if (getDefault() instanceof Boolean) {
                parsed = text.equalsIgnoreCase("true") ? Boolean.TRUE : text.equalsIgnoreCase("false") ? Boolean.FALSE : null;
            } else if (getDefault() instanceof Integer) {
                parsed = Integer.valueOf(text);
            } else if (getDefault() instanceof Double) {
                parsed = Double.valueOf(text);
            } else if (getDefault() instanceof Enum<?> choice) {
                parsed = List.of(choice.getDeclaringClass().getEnumConstants()).stream().filter(c -> c.toString().equalsIgnoreCase(text)).findFirst().orElse(null);
            }
            return parsed != null && rule().test(parsed) ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** False for the id of a block, structure or biome this server does not have. */
    public boolean known(MinecraftServer server, String entry) {
        if (!isIds() || entry.equals("*") || entry.endsWith(":*")) {
            return true;
        }
        boolean tag = entry.startsWith("#");
        ResourceLocation id = new ResourceLocation(tag ? entry.substring(1) : entry);
        var registry = switch (key) {
            case "blocks.placeableBlocks", "blocks.breakableBlocks" -> BuiltInRegistries.BLOCK;
            case "structures.blockedStructures" -> server.registryAccess().registryOrThrow(Registries.STRUCTURE);
            case "structures.blockedFeatures" -> server.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
            default -> server.registryAccess().registryOrThrow(Registries.BIOME);
        };
        return tag ? registry.getTagNames().map(TagKey::location).anyMatch(id::equals) : registry.containsKey(id);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> listOf(Object value) {
        return (List<Object>) value;
    }

    public boolean contains(Object entry) {
        return listOf(get()).contains(entry);
    }

    public void add(Object entry) {
        List<Object> entries = new ArrayList<>(listOf(get()));
        entries.add(entry);
        set(entries);
    }

    public void remove(Object entry) {
        List<Object> entries = new ArrayList<>(listOf(get()));
        entries.remove(entry);
        set(entries);
    }

    public List<String> entries() {
        return listOf(get()).stream().map(String::valueOf).collect(Collectors.toList());
    }

    /** Takes effect and is written to the file at once. */
    public void set(Object newValue) {
        ConfigFile.set(spec, value, newValue);
    }
}
