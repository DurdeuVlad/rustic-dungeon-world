# Changelog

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
