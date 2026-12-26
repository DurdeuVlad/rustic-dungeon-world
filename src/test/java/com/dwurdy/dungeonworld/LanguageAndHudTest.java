package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class LanguageAndHudTest {
    private static final Path RESOURCES = Path.of(System.getProperty("dungeonworld.resources", "src/main/resources"));
    private static final Pattern FULL_KEY = Pattern.compile("translatable\\(\"([a-z0-9_.]+[a-z0-9_])\"");
    private static final Pattern SHORT_KEY = Pattern.compile("(?:\\btr\\(|message\\(p, |message\\(target, |Texts\\.of\\()\"([a-z0-9_.]+[a-z0-9_])\"");

    @Test
    void everyMessageHasEnglishText() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(RESOURCES.resolve("assets/dungeonworld/lang/en_us.json"))).getAsJsonObject();
        int found = 0;
        try (Stream<Path> files = Files.walk(RESOURCES.resolveSibling("java"))) {
            for (Path file : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                for (Matcher m = FULL_KEY.matcher(source); m.find(); ++found) {
                    assertTrue(lang.has(m.group(1)), m.group(1));
                }
                for (Matcher m = SHORT_KEY.matcher(source); m.find(); ++found) {
                    assertTrue(lang.has("dungeonworld." + m.group(1)), m.group(1));
                }
            }
        }
        assertTrue(found > 40, "only found " + found + " message keys");
    }

    @Test
    void arrowPointsFromWhereThePlayerLooks() {
        assertEquals(0.0f, DungeonHudState.turn(0, 10, 0), 0.01f);      // zone south, looking south
        assertEquals(180.0f, DungeonHudState.turn(0, 10, 180), 0.01f);
        assertEquals(90.0f, DungeonHudState.turn(-10, 0, 0), 0.01f);    // west is to the right when looking south
        assertEquals(270.0f, DungeonHudState.turn(10, 0, 720), 0.01f);
        assertEquals(45.0f, DungeonHudState.turn(-10, 10, 0), 0.01f);
    }
}
