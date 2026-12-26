package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

class SettingsTest {
    private static final Path RESOURCES = Path.of(System.getProperty("dungeonworld.resources", "src/main/resources"));

    /** What 1.3.2 did. An update must never change how a server plays, so a change here needs a very good reason. */
    @Test
    void defaultsPlayLikeBeforeTheSettingsExisted() {
        Map<String, Object> expected = new TreeMap<>(Map.ofEntries(
            Map.entry("runSeconds", 3600), Map.entry("cooldownSeconds", 14400), Map.entry("extractionSeconds", 60), Map.entry("extractionRadiusBlocks", 3),
            Map.entry("extractionCooldownPercent", 50), Map.entry("deathCooldownPercent", 100), Map.entry("leaveCooldownPercent", 100), Map.entry("timeoutCooldownPercent", 100),
            Map.entry("showExtractionHint", true), Map.entry("portalKits", true), Map.entry("protectDungeon", true),
            Map.entry("blocks.adventureMode", true), Map.entry("blocks.placeableBlocks", List.of("minecraft:ladder", "minecraft:scaffolding")),
            Map.entry("blocks.breakableBlocks", List.of()), Map.entry("blocks.explosionsBreakBlocks", false),
            Map.entry("players.pvp", true), Map.entry("players.keepInventoryOnDeath", false), Map.entry("players.blockedCommands", List.of()),
            Map.entry("mobs.healthPercent", 100), Map.entry("mobs.damagePercent", 100), Map.entry("mobs.burnInDaylight", false),
            Map.entry("mobs.taggedMobLimit", 120), Map.entry("mobs.nearbyTaggedMobLimit", 40), Map.entry("mobs.nearbyBlocks", 96),
            Map.entry("relics.enabled", true), Map.entry("relics.tier1Percent", 25.0), Map.entry("relics.tier2Percent", 12.0), Map.entry("relics.tier3Percent", 5.0), Map.entry("relics.tier4Percent", 1.0),
            Map.entry("sky.daySeconds", 300), Map.entry("sky.nightSeconds", 1800), Map.entry("sky.dayColor", "#FF8C24"), Map.entry("sky.nightColor", "#38060C"),
            Map.entry("structures.blockedStructures", List.of("minecraft:*", "horror_element_mod:*")),
            Map.entry("structures.blockedFeatures", List.of("horror_element_mod:*", "minecraft:desert_well", "minecraft:fossil_upper", "minecraft:fossil_lower")),
            Map.entry("commands.onStart", List.of()), Map.entry("commands.onExtract", List.of()), Map.entry("commands.onDeath", List.of()), Map.entry("commands.onTimeout", List.of()), Map.entry("commands.onLeave", List.of()),
            Map.entry("biomes.extraBiomes", List.of()), Map.entry("biomes.extraBiomeChance", 35),
            Map.entry("reset.enabled", true), Map.entry("reset.whenDue", WeeklyReset.WhenDue.NEXT_RESTART), Map.entry("reset.timezone", "system"), Map.entry("reset.day", java.time.DayOfWeek.MONDAY),
            Map.entry("reset.hour", 5), Map.entry("reset.everyDays", 7), Map.entry("reset.warningMinutes", List.of(5, 1)), Map.entry("reset.keepBackups", 2)));
        Map<String, Object> actual = new TreeMap<>();
        Setting.all().stream().filter(s -> !s.isMessage()).forEach(s -> actual.put(s.key(), s.getDefault()));
        assertEquals(expected, actual);
    }

    @Test
    void everySettingIsExplained() throws IOException {
        String readme = Files.readString(RESOURCES.resolve("../../../README.md"));
        for (Setting setting : Setting.all()) {
            assertFalse(setting.description().isBlank(), setting.key());
            if (!setting.isMessage()) {
                assertTrue(readme.contains("`" + setting.key().replaceFirst("^reset\\.", "") + "`"), setting.key() + " is missing in README.md");
            }
        }
    }

    @Test
    void everyTextForPlayersCanBeReworded() throws IOException {
        JsonObject lang = JsonParser.parseString(Files.readString(RESOURCES.resolve("assets/dungeonworld/lang/en_us.json"))).getAsJsonObject();
        for (Setting setting : Setting.all()) {
            if (setting.isMessage()) {
                assertTrue(lang.has("dungeonworld." + setting.key().substring("messages.".length())), setting.key());
                assertEquals("", setting.getDefault());
            }
        }
        for (String key : List.of("portal.cooldown", "run.respawned", "extract.done", "status.ready", "reset.warning", "reset.due", "no_sleep")) {
            assertNotNull(Setting.find("messages." + key), key);
        }
        assertNull(Setting.find("messages.admin.ended"));
        assertEquals("\u00a7aDone\u00a7l! R&D", Texts.colored("&aDone&l! R&D"));
    }

    @Test
    void valuesAreCheckedBeforeTheyAreSaved() {
        assertEquals(20, Setting.find("deathcooldownpercent").parse("20"));
        assertNull(Setting.find("deathCooldownPercent").parse("-1"));
        assertNull(Setting.find("deathCooldownPercent").parse("half"));
        assertEquals(true, Setting.find("players.keepInventoryOnDeath").parse("TRUE"));
        assertNull(Setting.find("players.keepInventoryOnDeath").parse("yes"));
        assertEquals(2.5, Setting.find("relics.tier1Percent").parse("2.5"));
        assertEquals("#00ff00", Setting.find("sky.dayColor").parse("#00ff00"));
        assertNull(Setting.find("sky.dayColor").parse("green"));
        assertEquals(java.time.DayOfWeek.FRIDAY, Setting.find("reset.day").parse("friday"));
        assertNull(Setting.find("reset.timezone").parse("Mars/Base"));
        assertEquals("#c:ores", Setting.find("blocks.breakableBlocks").parse("#c:ores"));
        assertNull(Setting.find("blocks.breakableBlocks").parse("not an id"));
        assertEquals(30, Setting.find("reset.warningMinutes").parse("30"));
        assertNull(Setting.find("reset.warningMinutes").parse("0"));
        assertNull(Setting.find("reset.warningMinutes").parse("soon"));
    }

    @Test
    void idListsTakeIdsTagsModsAndEverything() {
        ResourceLocation ladder = ResourceLocation.parse("minecraft:ladder");
        assertTrue(new IdList(List.of("minecraft:ladder")).matches(ladder, tag -> false));
        assertTrue(new IdList(List.of("ladder")).matches(ladder, tag -> false));
        assertTrue(new IdList(List.of("minecraft:*")).matches(ladder, tag -> false));
        assertTrue(new IdList(List.of("*")).matches(ladder, tag -> false));
        assertTrue(new IdList(List.of("#minecraft:climbable")).matches(ladder, tag -> tag.toString().equals("minecraft:climbable")));
        assertFalse(new IdList(List.of("#minecraft:climbable", "minecraft:lad", "create:*", "Not An Id", "")).matches(ladder, tag -> false));
        assertFalse(IdList.valid("#"));
        assertFalse(IdList.valid(":*"));
    }

    @Test
    void blockedCommandsMatchWholeWords() {
        List<String> blocked = List.of("home", "/team home");
        assertTrue(PlayerRules.blocks(blocked, "home"));
        assertTrue(PlayerRules.blocks(blocked, "/Home base"));
        assertFalse(PlayerRules.blocks(blocked, "homes"));
        assertTrue(PlayerRules.blocks(blocked, "team home"));
        assertFalse(PlayerRules.blocks(blocked, "team list"));
        assertTrue(PlayerRules.blocks(List.of("*"), "msg Ana hi"));
        assertFalse(PlayerRules.blocks(List.of("*"), "dungeonworld leave"));
        assertFalse(PlayerRules.blocks(List.of(""), "home"));
    }

    @Test
    void rewardCommandsNeverSeeSelectorsAsNames() {
        assertEquals("give Vlad diamond", PlayerRules.fill("give %player% diamond", "Vlad", "0-1"));
        assertEquals("give 0-1 diamond", PlayerRules.fill("give %player% diamond", "@a", "0-1"));
    }

    @Test
    void dayAndNightKeepTheirOldLength() {
        for (long time = 0; time < 200_000L; time += 37L) {
            long phase = time % 42000L;
            long old = time / 42000L * 24000L + (phase < 6000L ? phase * 2L : 12000L + (phase - 6000L) / 3L);
            assertEquals(old, DungeonDayCycle.skyTime(time, 6000L, 36000L));
        }
        assertEquals(6000L, DungeonDayCycle.skyTime(12345L, 0L, 0L));
        assertTrue(DungeonDayCycle.skyTime(777L, 0L, 100L) % 24000L >= 12000L);
        assertTrue(DungeonDayCycle.skyTime(777L, 100L, 0L) % 24000L < 12000L);
    }
}
