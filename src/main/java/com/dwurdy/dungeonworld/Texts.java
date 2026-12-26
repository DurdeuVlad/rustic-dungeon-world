package com.dwurdy.dungeonworld;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Everything the server says to players. A server can reword each line in {@code config/dungeonworld-messages.toml};
 * lines left empty come from the language file of the player.
 */
public final class Texts {
    private static final String PREFIX = "dungeonworld.";
    /** Lines only operators read, and lines the client draws by itself. */
    private static final Pattern NOT_FOR_PLAYERS = Pattern.compile("(admin|nearest|config|hud)\\..*|reset\\.(next|waiting|off|now_.*)");
    private static final Pattern COLOR_CODE = Pattern.compile("&([0-9a-fk-or])");
    private static final Map<String, String> ENGLISH = new LinkedHashMap<>();
    private static final Map<String, ForgeConfigSpec.ConfigValue<String>> CUSTOM = new HashMap<>();
    static final ForgeConfigSpec SPEC;

    private Texts() {
    }

    /** {@code key} is the language key without {@code dungeonworld.} in front. */
    public static MutableComponent of(String key, Object... args) {
        ForgeConfigSpec.ConfigValue<String> custom = CUSTOM.get(key);
        String text = custom != null && SPEC.isLoaded() ? custom.get() : "";
        if (!text.isBlank()) {
            // No language file has this key, so everyone sees the text itself, with %s filled in.
            return Component.translatableWithFallback(PREFIX + "custom." + key, colored(text), args);
        }
        // The English text goes along for players whose own version of the mod does not know the line yet.
        return Component.translatableWithFallback(PREFIX + key, ENGLISH.get(key), args);
    }

    static String colored(String text) {
        return COLOR_CODE.matcher(text).replaceAll("\u00a7$1");
    }

    static {
        try (InputStream in = Texts.class.getResourceAsStream("/assets/dungeonworld/lang/en_us.json")) {
            JsonObject lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            lang.entrySet().stream().filter(e -> e.getKey().startsWith(PREFIX))
                .forEach(e -> ENGLISH.put(e.getKey().substring(PREFIX.length()), e.getValue().getAsString()));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        ENGLISH.forEach((key, english) -> {
            if (!NOT_FOR_PLAYERS.matcher(key).matches()) {
                CUSTOM.put(key, b.comment("Leave empty for the normal text, in the language of the player: " + english,
                    "Colors: &a, &c, &l and so on. Keep the %s where the normal text has one.").define(List.of(key.split("\\.")), ""));
            }
        });
        SPEC = b.build();
    }
}
