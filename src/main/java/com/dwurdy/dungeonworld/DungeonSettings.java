package com.dwurdy.dungeonworld;

import java.util.List;
import java.util.regex.Pattern;
import net.minecraftforge.common.ForgeConfigSpec;

/** The rules of the dungeon, in {@code config/dungeonworld-common.toml}. {@code /dungeonworld config} finds every key by itself. */
public final class DungeonSettings {
    private static final Pattern COLOR = Pattern.compile("#[0-9a-fA-F]{6}");
    static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue RUN_SECONDS;
    public static final ForgeConfigSpec.IntValue COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.IntValue EXTRACTION_SECONDS;
    public static final ForgeConfigSpec.IntValue EXTRACTION_RADIUS;
    public static final ForgeConfigSpec.IntValue EXTRACTION_COOLDOWN_PERCENT;
    public static final ForgeConfigSpec.IntValue DEATH_COOLDOWN_PERCENT;
    public static final ForgeConfigSpec.IntValue LEAVE_COOLDOWN_PERCENT;
    public static final ForgeConfigSpec.IntValue TIMEOUT_COOLDOWN_PERCENT;
    public static final ForgeConfigSpec.BooleanValue EXTRACTION_HINT;
    public static final ForgeConfigSpec.BooleanValue PORTAL_KITS;
    public static final ForgeConfigSpec.BooleanValue PROTECT_DUNGEON;

    public static final ForgeConfigSpec.BooleanValue ADVENTURE_MODE;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> PLACEABLE_BLOCKS;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BREAKABLE_BLOCKS;
    public static final ForgeConfigSpec.BooleanValue EXPLOSIONS_BREAK_BLOCKS;

    public static final ForgeConfigSpec.BooleanValue PVP;
    public static final ForgeConfigSpec.BooleanValue KEEP_INVENTORY;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOCKED_COMMANDS;

    public static final ForgeConfigSpec.IntValue MOB_HEALTH_PERCENT;
    public static final ForgeConfigSpec.IntValue MOB_DAMAGE_PERCENT;
    public static final ForgeConfigSpec.BooleanValue MOBS_BURN;
    public static final ForgeConfigSpec.IntValue TAGGED_MOB_LIMIT;
    public static final ForgeConfigSpec.IntValue NEARBY_TAGGED_MOB_LIMIT;
    public static final ForgeConfigSpec.IntValue NEARBY_BLOCKS;

    public static final ForgeConfigSpec.BooleanValue RELICS;
    public static final List<ForgeConfigSpec.DoubleValue> RELIC_PERCENT;

    public static final ForgeConfigSpec.IntValue DAY_SECONDS;
    public static final ForgeConfigSpec.IntValue NIGHT_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<String> DAY_COLOR;
    public static final ForgeConfigSpec.ConfigValue<String> NIGHT_COLOR;

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOCKED_STRUCTURES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> BLOCKED_FEATURES;

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ON_START;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ON_EXTRACT;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ON_DEATH;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ON_TIMEOUT;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ON_LEAVE;

    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> EXTRA_BIOMES;
    public static final ForgeConfigSpec.IntValue EXTRA_BIOME_CHANCE;

    private DungeonSettings() {
    }

    /** Lists accept any string, so one typo is reported and skipped instead of resetting the whole list. */
    private static ForgeConfigSpec.ConfigValue<List<? extends String>> strings(ForgeConfigSpec.Builder b, String key, String... defaults) {
        return b.defineListAllowEmpty(key, List.of(defaults), ExtraBiomeEntries::isString);
    }

    static boolean isColor(Object value) {
        return value instanceof String text && COLOR.matcher(text).matches();
    }

    /** A {@code #RRGGBB} setting as a number. */
    static int color(ForgeConfigSpec.ConfigValue<String> setting) {
        return Integer.parseInt(setting.get().substring(1), 16);
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        RUN_SECONDS = b.comment("Real seconds per expedition; continues while offline. Applies to expeditions that start from now on.").defineInRange("runSeconds", 3600, 10, 86400);
        COOLDOWN_SECONDS = b.comment("Real seconds after an expedition ends before re-entry.").defineInRange("cooldownSeconds", 14400, 0, 604800);
        EXTRACTION_SECONDS = b.comment("Seconds a player has to stand on an extraction pad.").defineInRange("extractionSeconds", 60, 1, 600);
        EXTRACTION_RADIUS = b.comment("How far from the marker in the middle of the pad a player may stand, in blocks to each side. 3 is the whole pad.").defineInRange("extractionRadiusBlocks", 3, 0, 8);
        EXTRACTION_COOLDOWN_PERCENT = b.comment("Percent of the cooldown charged after leaving through an extraction zone.",
                "This is the reward for extracting: 50 halves the wait, 0 removes it, 100 makes it the same as any other way out.").defineInRange("extractionCooldownPercent", 50, 0, 100);
        DEATH_COOLDOWN_PERCENT = b.comment("Percent of the cooldown charged after dying in the dungeon. 200 doubles the wait.").defineInRange("deathCooldownPercent", 100, 0, 1000);
        LEAVE_COOLDOWN_PERCENT = b.comment("Percent of the cooldown charged after /dungeonworld leave, or after another mod or a teleport took the player out.").defineInRange("leaveCooldownPercent", 100, 0, 1000);
        TIMEOUT_COOLDOWN_PERCENT = b.comment("Percent of the cooldown charged when the time runs out.").defineInRange("timeoutCooldownPercent", 100, 0, 1000);
        EXTRACTION_HINT = b.comment("Show players on an expedition the distance and direction to the nearest extraction zone.").define("showExtractionHint", true);
        PORTAL_KITS = b.comment("Let players build dungeon portals with the craftable portal kit.",
                "Turn this off if only operators should place portals (/dungeonworld portal). To change the price, override the recipe dungeonworld:portal_kit.").define("portalKits", true);
        PROTECT_DUNGEON = b.comment("Keep the dungeon intact for everyone without the permission dungeonworld.bypass (operators have it).",
                "The section [blocks] says what is still allowed. false turns that whole section off: players break and place what they like.").define("protectDungeon", true);

        b.comment("What players may do to the dungeon while protectDungeon is on.",
                "Lists take block ids (\"minecraft:ladder\"), tags (\"#minecraft:wool\"), everything of a mod (\"minecraft:*\") or everything (\"*\").").push("blocks");
        ADVENTURE_MODE = b.comment("Put players in adventure mode for the expedition and give them their old game mode back afterwards.",
                "false leaves the game mode alone. The two lists below still count then, but adventure mode is also what stops buckets, item frames and tools that change blocks.").define("adventureMode", true);
        PLACEABLE_BLOCKS = strings(b.comment("Blocks players can place."), "placeableBlocks", "minecraft:ladder", "minecraft:scaffolding");
        BREAKABLE_BLOCKS = strings(b.comment("Blocks players can break. Add \"minecraft:ladder\" to let them pick up ladders again, or \"#forge:ores\" for mining.",
                "Players need Dungeon World 1.4.0 or later themselves for this."), "breakableBlocks");
        EXPLOSIONS_BREAK_BLOCKS = b.comment("Let explosions destroy blocks.").define("explosionsBreakBlocks", false);
        b.pop();

        b.comment("Rules for players inside the dungeon.").push("players");
        PVP = b.comment("Players can hurt each other in the dungeon. false makes the dungeon peaceful between players, also when pvp is on for the server.",
                "true changes nothing: the server's own pvp setting still counts.").define("pvp", true);
        KEEP_INVENTORY = b.comment("Players who die in the dungeon keep their items and experience.",
                "false follows the gamerule keepInventory. Extra slots from other mods (such as Curios) follow the rules of that mod.").define("keepInventoryOnDeath", false);
        BLOCKED_COMMANDS = strings(b.comment("Commands players can't use in the dungeon, without the slash.",
                "\"home\" blocks /home and everything after it, \"team home\" only that part of /team, \"*\" blocks everything except /dungeonworld.",
                "Players with the permission dungeonworld.bypass can still use them. Example: [\"home\", \"tpa\", \"spawn\", \"back\"]"), "blockedCommands");
        b.pop();

        b.comment("Monsters in the dungeon. Which monsters spawn is up to datapacks: see the biome modifiers in data/dungeonworld/forge/biome_modifier.").push("mobs");
        MOB_HEALTH_PERCENT = b.comment("Health of monsters in percent of normal. Applies to monsters that spawn or load from now on. A monster keeps what it got.").defineInRange("healthPercent", 100, 10, 1000);
        MOB_DAMAGE_PERCENT = b.comment("Damage monsters deal to players in percent of normal.").defineInRange("damagePercent", 100, 0, 1000);
        MOBS_BURN = b.comment("Let undead burn in the daylight of the dungeon, as in the Overworld.").define("burnInDaylight", false);
        TAGGED_MOB_LIMIT = b.comment("Most monsters with the entity tag rustic_dungeon_free_spawn that can be alive in the dungeon. -1 is no limit.",
                "In Control rules can give monsters this tag. Monsters without it follow the normal spawn rules of the game.").defineInRange("taggedMobLimit", 120, -1, 10000);
        NEARBY_TAGGED_MOB_LIMIT = b.comment("The same limit, for the area around the spot where the next one would spawn. -1 is no limit.").defineInRange("nearbyTaggedMobLimit", 40, -1, 10000);
        NEARBY_BLOCKS = b.comment("Size of that area: distance from the spot in blocks.").defineInRange("nearbyBlocks", 96, 1, 512);
        b.pop();

        b.comment("Relics from RPG Series mods in dungeon chests. Without such a mod this does nothing.",
                "The items come from the item tags rpg_series:loot_tier/tier_1_relics to tier_4_relics. Changes apply after /reload or a restart.").push("relics");
        RELICS = b.comment("Add relics to dungeon chests.").define("enabled", true);
        RELIC_PERCENT = List.of(
            b.comment("Chance per chest of a tier 1 relic, in percent.").defineInRange("tier1Percent", 25.0, 0.0, 100.0),
            b.comment("Chance per chest of a tier 2 relic, in percent.").defineInRange("tier2Percent", 12.0, 0.0, 100.0),
            b.comment("Chance per chest of a tier 3 relic, in percent.").defineInRange("tier3Percent", 5.0, 0.0, 100.0),
            b.comment("Chance per chest of a tier 4 relic, in percent.").defineInRange("tier4Percent", 1.0, 0.0, 100.0));
        b.pop();

        b.comment("Day, night and the color of the sky in the dungeon.").push("sky");
        DAY_SECONDS = b.comment("Length of the day in seconds. 0 skips the day.").defineInRange("daySeconds", 300, 0, 86400);
        NIGHT_SECONDS = b.comment("Length of the night in seconds. 0 skips the night.").defineInRange("nightSeconds", 1800, 0, 86400);
        DAY_COLOR = b.comment("Color of the sky by day, as #RRGGBB.", "Players need Dungeon World 1.4.0 or later themselves to see other colors.").define("dayColor", "#FF8C24", DungeonSettings::isColor);
        NIGHT_COLOR = b.comment("Color of the sky at night, as #RRGGBB.").define("nightColor", "#38060C", DungeonSettings::isColor);
        b.pop();

        b.comment("What never generates in the dungeon. Lists take ids, tags (\"#modid:tag\"), everything of a mod (\"minecraft:*\") or everything (\"*\").",
                "Changes apply to chunks that generate from now on; a reset regenerates everything.").push("structures");
        BLOCKED_STRUCTURES = strings(b.comment("Structures that never generate. Add one of the dungeon's own to leave it out, and another dungeon takes its place:",
                "\"dungeonworld:dungeons_arise_keep_kayra\". The ids are listed by /place structure dungeonworld: with tab.",
                "Don't add dungeonworld:extraction_zone, players would have no way out but the clock.",
                "Taking \"minecraft:*\" out is only half of the way to vanilla structures: the biomes in dungeonworld:is_dungeon also have to be added to the structure's biome tag with a datapack."), "blockedStructures", "minecraft:*", "horror_element_mod:*");
        BLOCKED_FEATURES = strings(b.comment("Smaller generated things (placed features) that never generate, such as wells, fossils and ores."), "blockedFeatures",
                "horror_element_mod:*", "minecraft:desert_well", "minecraft:fossil_upper", "minecraft:fossil_lower");
        b.pop();

        b.comment("Commands the server runs for a player, for example to give rewards, money or experience from other mods.",
                "Written without the slash. %player% is the name of the player, %uuid% their id. They run with the level function-permission-level from server.properties (2 unless changed).",
                "Example: [\"give %player% minecraft:diamond 2\", \"say %player% made it out!\"]").push("commands");
        ON_START = strings(b.comment("When an expedition starts, after the player arrived in the dungeon."), "onStart");
        ON_EXTRACT = strings(b.comment("After leaving through an extraction zone."), "onExtract");
        ON_DEATH = strings(b.comment("After dying in the dungeon, once the player has respawned."), "onDeath");
        ON_TIMEOUT = strings(b.comment("After the time ran out."), "onTimeout");
        ON_LEAVE = strings(b.comment("After leaving early."), "onLeave");
        b.pop();

        b.comment("Mix biomes from other mods into the dungeon dimension.",
                "Biomes can also be added with a datapack: add them to the biome tag dungeonworld:extra_biomes",
                "(data/dungeonworld/tags/worldgen/biome/extra_biomes.json). Entries from both places are combined.",
                "Changes apply to chunks generated after a restart; the reset regenerates the whole dimension.").push("biomes");
        EXTRA_BIOMES = strings(b.comment("Biome ids (\"modid:biome\") or biome tags (\"#modid:tag\") to mix in.",
                "Entries whose mod is not installed are skipped with a warning in the log.",
                "Example: [\"biomesoplenty:lavender_field\", \"#minecraft:is_jungle\"]"), "extraBiomes");
        EXTRA_BIOME_CHANCE = b.comment("Percent of dungeon land regions that use one of the extra biomes instead of a built-in one.",
                "Each region still keeps the terrain shape of the built-in biome it replaces. 0 turns extra biomes off.").defineInRange("extraBiomeChance", 35, 0, 100);
        b.pop();
        SPEC = b.build();
    }

    /** Parsed forms of the id lists. */
    static final IdList.Cached PLACEABLE = new IdList.Cached(PLACEABLE_BLOCKS);
    static final IdList.Cached BREAKABLE = new IdList.Cached(BREAKABLE_BLOCKS);
    static final IdList.Cached NO_STRUCTURES = new IdList.Cached(BLOCKED_STRUCTURES);
    static final IdList.Cached NO_FEATURES = new IdList.Cached(BLOCKED_FEATURES);
}
