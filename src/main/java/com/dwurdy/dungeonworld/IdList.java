package com.dwurdy.dungeonworld;

import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;

/**
 * A config list of ids. An entry is an id ({@code minecraft:ladder}, or {@code ladder} for short), a tag
 * ({@code #minecraft:climbable}), everything of one mod ({@code minecraft:*}) or everything ({@code *}).
 */
public final class IdList {
    private final List<String> source;
    private final List<Predicate<Query>> rules = new ArrayList<>();

    private record Query(ResourceLocation id, Predicate<ResourceLocation> inTag) {
    }

    public IdList(List<String> source) {
        this.source = List.copyOf(source);
        for (String entry : this.source) {
            Predicate<Query> rule = parse(entry.trim());
            if (rule != null) {
                rules.add(rule);
            } else if (!entry.isBlank()) {
                LogUtils.getLogger().warn("Dungeon World: ignoring \"{}\" in the config, it is not an id, #tag, mod:* or *", entry);
            }
        }
    }

    public static boolean valid(String entry) {
        return parse(entry.trim()) != null;
    }

    private static Predicate<Query> parse(String entry) {
        if (entry.equals("*")) {
            return query -> true;
        }
        if (entry.endsWith(":*")) {
            String namespace = entry.substring(0, entry.length() - 2);
            return ResourceLocation.isValidNamespace(namespace) && !namespace.isEmpty() ? query -> query.id().getNamespace().equals(namespace) : null;
        }
        boolean tag = entry.startsWith("#");
        String name = tag ? entry.substring(1) : entry;
        ResourceLocation id = name.isEmpty() ? null : ResourceLocation.tryParse(name);
        if (id == null) {
            return null;
        }
        return tag ? query -> query.inTag().test(id) : query -> query.id().equals(id);
    }

    public List<String> source() {
        return source;
    }

    public boolean matches(ResourceLocation id, Predicate<ResourceLocation> inTag) {
        if (rules.isEmpty()) {
            return false;
        }
        Query query = new Query(id, inTag);
        for (Predicate<Query> rule : rules) {
            if (rule.test(query)) {
                return true;
            }
        }
        return false;
    }

    /** Parses a config list again only after it changed. World generation threads read this too. */
    public static final class Cached {
        private final Supplier<? extends List<? extends String>> config;
        private volatile IdList parsed = new IdList(List.of());

        Cached(Supplier<? extends List<? extends String>> config) {
            this.config = config;
        }

        public IdList get() {
            List<? extends String> now = config.get();
            IdList current = parsed;
            if (!current.source.equals(now)) {
                parsed = current = new IdList(List.copyOf(now));
            }
            return current;
        }
    }
}
