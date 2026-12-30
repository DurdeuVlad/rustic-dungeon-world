# Changelog

## 1.4.2+mc1.20.1

### Fixed
- **Removing Dungeon World no longer locks the world.** Minecraft 1.20.1 refused to open a world again once Dungeon World was taken out of the mods folder. If you already took it out: put this version in, start and stop the world once, then take it out again.

### Changed

- New mod logo.

## 1.4.1+mc1.20.1 - 2026-12-26

### Fixed
- **Modpacks that ship their own settings in `defaultconfigs`:** on a busy computer the first start could put some of those settings back to their defaults. This happened in 4 of 300 starts with every processor core busy.
- **Changing `config/dungeonworld-client.toml` while you play:** the file is now read the same careful way as the server's files, so saving it in an editor can no longer reset your colors and your timer position.

## 1.4.0+mc1.20.1 - 2026-12-26

Make the dungeon your own: 35 new settings, every one of them also a command, and nothing plays differently until you change it. Players with 1.3.1 can still join a 1.4.0 server and the other way round. Only breaking the blocks you allow and the sky colors need 1.4.0 on both sides.

### Added
- **`/dungeonworld config`** shows, explains and changes every server setting in the game, from the console or from a command block. Changes are saved at once.
- **Blocks:** choose which blocks players can place and break in the dungeon (`blocks.placeableBlocks`, `blocks.breakableBlocks`), by id, tag, whole mod or all. Turn adventure mode off, or let explosions break blocks.
- **Ends of an expedition:** a separate share of the cooldown for dying, leaving and running out of time, next to the one for extracting.
- **Players:** keep items and experience after dying in the dungeon, turn PvP off in there, and block commands such as `/home` and `/tpa` during an expedition.
- **Rewards without code:** commands the server runs when an expedition starts and for each way it ends, such as `give %player% minecraft:diamond 2` after extracting.
- **Monsters:** health, damage, burning in daylight, and the limits for monsters from In Control rules.
- **Reset:** every N days instead of every week (`everyDays`), and your own warning times (`warningMinutes`).
- **World:** length of day and night, sky colors, chances of relics, and a list of structures that never generate. Add a dungeon to the list and another one takes its place.
- **Texts:** reword everything the mod tells players in `config/dungeonworld-messages.toml`, with colors. Lines you leave empty stay in the language of the player.
- **Permission nodes** for LuckPerms and similar mods, for each admin command, for entering and for bypassing the rules. Without such a mod the operator levels are as before.
- For each player: colors of the timer, when it turns red, and a switch for the pointer (`config/dungeonworld-client.toml`).

### Changed
- Changing the reset schedule on a running server counts from that moment. Before, a new day or hour could count as a missed reset.
- If someone takes the arrival platform apart, it is built again for the next player instead of keeping everyone out until an operator runs `/dungeonworld repair`.

## 1.3.1+mc1.20.1 - 2026-12-25

Dungeon World is now also available for Minecraft 1.20.1 on Forge, with everything from version 1.3.1: craftable portal kits, the timer with a pointer to the way out, extraction zones and the weekly reset. The server and every player need it.

### Needs
- Forge 47.1.10 or later. NeoForge 47.1.106 works too, but Bosses' Rise 2.1.2 does not start on it.
- When Dungeons Arise 2.1.57 or later
- Optional: Born in Chaos 1.7.4 or later, Bosses' Rise 1.0.9 or later, In Control

### Different from the 1.21.1 version
- When Dungeons Arise has no Mining Complex and no Kisegi Sanctuary for 1.20.1. The Small Prairie House takes their place.
- There is no settings screen in the mod list. Change the settings in the `config` folder.
- Worlds cannot be moved between the two versions.

### Fixed since 1.3.1
- After an extraction the server placed the player at the dungeon coordinates in the Overworld for a moment before they appeared at their portal.

## 1.3.1 - 2026-12-24

The pointer now leads to the nearest extraction zone. Only the server needs this update: players with 1.3.0 can still join.

### Fixed
- The pointer and `/dungeonworld nearest` skipped extraction zones and sent players to one farther away, on busy servers even while they stood on a zone. A chunk that took longer than one tick to load was remembered as having no zone until the server restarted.

## 1.3.0 - 2026-12-22

Players can now build their own portals, the dungeon tells them where the way out is, and the mod fits into any 1.21.1 NeoForge pack. Update the server and every client together: a 1.2.x client cannot join a 1.3.0 server.

### Added
- **Portal kit**, a craftable item (6 crying obsidian, 2 eyes of ender, 1 diamond) that builds a working dungeon portal, so survival players no longer need an operator. Break the frame to get the kit back. Kits respect claims and spawn protection. Turn them off with `portalKits`.
- **Pointer to the way out**: the timer now also shows the distance and direction to the nearest extraction zone. Turn it off with `showExtractionHint`.
- **A reason to extract**: leaving through an extraction zone costs only half the cooldown. Change it with `extractionCooldownPercent`.
- New settings: `extractionSeconds`, `protectDungeon`, the position of the timer on screen (`hudAnchor`, `hudOffset` in the client config), and how many old dungeons the weekly reset keeps (`keepBackups`).
- Dungeon World has its own creative tab, and every message can be translated.
- Operators in creative or spectator mode can walk around the dungeon without starting an expedition, and admin commands work from the server console.

### Changed
- **The weekly reset no longer stops the server by default.** When it is due, it now happens at the next restart. To get the old behaviour back (warn players, then stop the server at that time), set `whenDue = "STOP_SERVER"` in `config/dungeonworld-reset.toml`.
- New config files use the time zone of the server instead of Europe/Bucharest. Existing config files keep their setting.
- The weekly reset keeps the two newest old dungeons in `<world>/dungeon-world-backups` and **deletes older ones**. Set `keepBackups = -1` to keep all of them.
- A reset no longer costs players inside the dungeon their cooldown, and `/dungeonworld reset now` works in single player too.
- Players get back the game mode they had before the expedition.
- The arrival platform is built on the land closest to 0, 0 instead of always at 0, 0, which could be open sea.
- The dungeon generates about twice as fast as in 1.2.1, with the same terrain.
- `/dungeonworld nearest` searches 160 chunks by default and up to 512.

### Fixed
- The first player to enter a new dungeon froze the whole server, for 26 seconds in a pack of 200 mods. The arrival area is now generated in the background while the portal says it is preparing.
- Logging in after a reset froze the server for players who had logged off inside the dungeon.
- Beds in the dungeon no longer explode when a player tries to sleep in them.
- Worlds without Born in Chaos logged 58 errors on every start.
- A damaged reset file no longer keeps the server from starting.
- Extra biomes that would crash world generation ("Feature order cycle found") are skipped with a warning, and unknown biomes from overworld mods no longer break the dungeon.

### Compatibility
- Works with NeoForge 21.1.172 and later (was 21.1.248), When Dungeons Arise 2.1.64 and later, and any 1.21.1 version of Bosses' Rise, Born in Chaos and In Control. Structures that an older version does not have yet are left out.
- Every change is now checked automatically on real servers with 11 combinations of these mods, Terralith, Tectonic and Oh The Biomes We've Gone.

## 1.2.1 - 2026-12-21

### Changed
- The extraction marker has its own texture: a steel-framed green pad with arrows pointing up, so players can see where to leave the dungeon. It used to borrow lime glazed terracotta. The block id is unchanged.
- The NeoForge mod list now shows a Dungeon World logo (#4).

## 1.2.0 - 2026-12-21

### Fixed
- Extraction zones did nothing: the `extraction_zone` structure template still named the 1.0.0 block id `rustic_dungeon_world:extraction_marker`, so the game dropped the marker block when placing the pad and no extraction could start. The template now uses `dungeonworld:extraction_marker`. Existing pads in a world stay broken until the next weekly reset regenerates the dimension.
- The world no longer crashes on load without Bosses'Rise. Bosses'Rise and Born in Chaos structures, structure sets, structure tag entries and Born in Chaos chest loot now load only when those mods are installed (NeoForge `mod_loaded` conditions). Reported on CurseForge by Oshanz.
- The When Dungeons Arise Illager Corsair copy exceeded vanilla's jigsaw size limit (128 plus 12 terrain padding). It only loaded because Bosses'Rise raises that limit for every mod. It now uses `terrain_adaptation: none`, matching When Dungeons Arise's own definition.

### Added
- Mix biomes from any mod into the dungeon: `biomes.extraBiomes` and `biomes.extraBiomeChance` in `dungeonworld-common.toml`, and the `dungeonworld:extra_biomes` biome tag for datapacks and KubeJS. See the README.
- Unit tests for the region layout, the config parser and the optional-mod data rules.

## 1.1.0 - 2026-11-13

First public release. Minecraft 1.21.1, NeoForge 21.1.248+, Java 21. MIT licensed.

### Breaking
- Renamed from "Rustic Dungeon World" to **Dungeon World**. Mod id `rustic_dungeon_world` -> `dungeonworld`; Java package `dev.rustic.dungeonworld` -> `com.dwurdy.dungeonworld`.
- The dimension is now `dungeonworld:dungeon` (was `rustic_dungeon_world:dungeon`), the HUD payload is `dungeonworld:timer`, and the config file is `config/dungeonworld-reset.toml` (was `rustic_dungeon_world-reset.toml`). Update datapacks, loot predicates, In Control rules and configs that reference the old id.
- Existing dungeon-dimension data does not carry over.
- **When Dungeons Arise is now a required dependency.** Bosses' Rise, Born in Chaos and In Control remain optional.

### Added
- `/dungeonworld nearest [radius]` (op 2): bounded, off-tick search for extraction zones (default 32, max 100 chunks). Use it instead of vanilla `/locate`, which stalls a fresh dimension for minutes.
- Admin commands: `list`, `end <player>`, `resetcooldown [player]`, `repair`, `reset [now]`.

### Fixed
- Manual reset (`/dungeonworld reset now`) now archives the dimension on the next startup instead of restarting into the stale world.
- Entering with a missing landing lodestone no longer throws `IllegalStateException`; entry is refused with a clear message and `/dungeonworld repair` rebuilds the platform.
- A missing portal apron or return spot now gives a clear message or a safe fallback instead of failing silently.

### Compatibility
- Kept unchanged: the `rustic_dungeon_free_spawn` entity tag and the `data/rustic-dungeon-reset.properties` reset state file.

## 1.0.0
- Original private release (as "Rustic Dungeon World").
