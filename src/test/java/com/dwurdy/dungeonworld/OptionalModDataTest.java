package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Guards the fix for "the world crashes on load without Bosses'Rise": every piece of data that
 * points into an optional mod must only load when that mod is present.
 */
class OptionalModDataTest {
    private static final Set<String> OPTIONAL_MODS = Set.of("block_factorys_bosses", "born_in_chaos_v1");
    private static final Path DATA = Path.of(System.getProperty("dungeonworld.resources", "src/main/resources"), "data", "dungeonworld");

    private static JsonObject read(Path file) {
        try {
            return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static List<Path> json(String dir) throws IOException {
        try (Stream<Path> files = Files.list(DATA.resolve(dir))) {
            return files.filter(p -> p.toString().endsWith(".json")).sorted().toList();
        }
    }

    private static String namespace(String id) {
        return id.substring(0, id.indexOf(':'));
    }

    /** The mod a file's conditions require, or null when it always loads. "!" prefix means "not loaded". */
    private static String condition(JsonObject file) {
        if (!file.has("neoforge:conditions")) {
            return null;
        }
        JsonArray conditions = file.getAsJsonArray("neoforge:conditions");
        assertEquals(1, conditions.size());
        JsonObject c = conditions.get(0).getAsJsonObject();
        if (c.get("type").getAsString().equals("neoforge:not")) {
            JsonObject inner = c.getAsJsonObject("value");
            assertEquals("neoforge:mod_loaded", inner.get("type").getAsString());
            return "!" + inner.get("modid").getAsString();
        }
        assertEquals("neoforge:mod_loaded", c.get("type").getAsString());
        return c.get("modid").getAsString();
    }

    /** structure id -> mod it needs (null when none). */
    private static Map<String, String> structureNeeds() throws IOException {
        Map<String, String> needs = new HashMap<>();
        for (Path file : json("worldgen/structure")) {
            JsonObject s = read(file);
            String type = namespace(s.get("type").getAsString());
            String pool = s.has("start_pool") ? namespace(s.get("start_pool").getAsString()) : null;
            String needed = OPTIONAL_MODS.contains(type) ? type : OPTIONAL_MODS.contains(pool) ? pool : null;
            String id = "dungeonworld:" + file.getFileName().toString().replace(".json", "");
            assertEquals(needed, condition(s), id + " must load only when the mod it uses is installed");
            needs.put(id, needed);
        }
        return needs;
    }

    @Test
    void structuresFromOptionalModsAreConditional() throws IOException {
        Map<String, String> needs = structureNeeds();
        assertEquals(5, needs.values().stream().filter("block_factorys_bosses"::equals).count());
        assertEquals(31, needs.values().stream().filter("born_in_chaos_v1"::equals).count());
    }

    @Test
    void structureSetsOnlyReferenceStructuresThatLoadWithThem() throws IOException {
        Map<String, String> needs = structureNeeds();
        for (Path file : json("worldgen/structure_set")) {
            JsonObject set = read(file);
            String cond = condition(set);
            for (JsonElement e : set.getAsJsonArray("structures")) {
                String structure = e.getAsJsonObject().get("structure").getAsString();
                assertTrue(needs.containsKey(structure), file + " references unknown " + structure);
                String need = needs.get(structure);
                if (need != null) {
                    assertEquals(need, cond, file.getFileName() + " references " + structure + " so it needs the same condition");
                }
            }
        }
    }

    @Test
    void bornInChaosFallbackSetMatchesTheMixedSet() throws IOException {
        JsonObject mixed = read(DATA.resolve("worldgen/structure_set/dungeon_mix.json"));
        JsonObject fallback = read(DATA.resolve("worldgen/structure_set/dungeon_mix_without_born_in_chaos.json"));
        assertEquals("born_in_chaos_v1", condition(mixed));
        assertEquals("!born_in_chaos_v1", condition(fallback));
        assertEquals(mixed.get("placement"), fallback.get("placement"), "same spacing and salt, so When Dungeons Arise layouts match");
        JsonArray expected = new JsonArray();
        for (JsonElement e : mixed.getAsJsonArray("structures")) {
            if (!e.getAsJsonObject().get("structure").getAsString().contains("born_in_chaos")) {
                expected.add(e);
            }
        }
        assertEquals(40, expected.size());
        assertEquals(expected, fallback.getAsJsonArray("structures"));
    }

    @Test
    void structureTagsTolerateMissingOptionalStructures() throws IOException {
        Map<String, String> needs = structureNeeds();
        for (Path file : json("tags/worldgen/structure")) {
            for (JsonElement e : read(file).getAsJsonArray("values")) {
                if (e.isJsonPrimitive()) {
                    String id = e.getAsString();
                    assertEquals(null, needs.get(id), file.getFileName() + ": " + id + " must be {\"id\": ..., \"required\": false}");
                } else {
                    JsonObject o = e.getAsJsonObject();
                    assertFalse(o.get("required").getAsBoolean());
                    assertTrue(needs.get(o.get("id").getAsString()) != null, "only optional structures are marked optional");
                }
            }
        }
    }

    /**
     * Vanilla rejects a jigsaw structure whose max_distance_from_center plus terrain padding (12 unless
     * terrain_adaptation is none) exceeds 128. Bosses'Rise lifts that cap to 2048 for everyone, which hid
     * this until it was uninstalled; only structures that load with Bosses'Rise may rely on it.
     */
    @Test
    void jigsawStructuresFitVanillaSizeLimitWithoutBossesRise() throws IOException {
        for (Path file : json("worldgen/structure")) {
            JsonObject s = read(file);
            if (!s.get("type").getAsString().equals("minecraft:jigsaw") || "block_factorys_bosses".equals(condition(s))) {
                continue;
            }
            JsonElement max = s.get("max_distance_from_center");
            int distance = max.isJsonPrimitive() ? max.getAsInt() : Math.max(max.getAsJsonObject().get("horizontal").getAsInt(), max.getAsJsonObject().has("vertical") ? max.getAsJsonObject().get("vertical").getAsInt() : 0);
            String adaptation = s.has("terrain_adaptation") ? s.get("terrain_adaptation").getAsString() : "none";
            int padding = adaptation.equals("none") ? 0 : 12;
            assertTrue(distance + padding <= 128, file.getFileName() + ": " + distance + " + " + padding + " > 128");
        }
    }

    @Test
    void lootTablesWithOptionalModItemsAreConditional() throws IOException {
        Path dir = DATA.getParent().resolve("minecraft/loot_table/chests");
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".json")).toList()) {
                String text = Files.readString(file);
                for (String mod : OPTIONAL_MODS) {
                    if (text.contains("\"" + mod + ":")) {
                        assertEquals(mod, condition(read(file)), file.getFileName() + " uses " + mod + " items");
                    }
                }
            }
        }
    }

    @Test
    void extraBiomeTagShipsEmptyAndAdditive() {
        JsonObject tag = read(DATA.resolve("tags/worldgen/biome/extra_biomes.json"));
        assertFalse(tag.get("replace").getAsBoolean());
        assertEquals(0, tag.getAsJsonArray("values").size());
    }
}
