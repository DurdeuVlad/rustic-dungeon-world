# Dungeon World

Timed adventure expeditions through a shared dungeon dimension (Minecraft 1.21.1, NeoForge 21.1.248).

Formerly "Rustic Dungeon World" (renamed in 1.1.0). Rebuilt into a maintained source repository from the compiled `rustic-dungeon-world-1.0.0.jar` (provenance: decompiled with CFR 0.152 and refactored; behavior preserved).

## Features
- One-hour expeditions through operator-built portals; four-hour cooldown on completion, expiry, leave, or death.
- Shared dungeon dimension with overworld-like terrain (dedicated biomes), WDA/Bosses'Rise/Born in Chaos structures, extraction zones, relic loot.
- Adventure-mode enforcement for non-operators; block/explosion protection inside the dimension.
- Weekly world reset (Europe/Bucharest, Monday 05:00 default) with wall-clock persistence across restarts.
- Countdown HUD via custom payload (`dungeonworld:timer`).

## Commands
| Command | Who | What |
|---|---|---|
| `/dungeonworld` | anyone | own status (remaining run / next run / ready) |
| `/dungeonworld leave` | anyone | end your expedition early, return to portal |
| `/dungeonworld portal` | op 2 | build a 4x5 crying-obsidian portal 4 blocks north |
| `/dungeonworld resetcooldown [player]` | op 2 | clear a cooldown (self by default) |
| `/dungeonworld end <player>` | op 2 | force-end a running expedition |
| `/dungeonworld list` | op 2 | active expeditions + cooldowns |
| `/dungeonworld repair` | op 2 | rebuild the missing landing platform (crash-safe) |
| `/dungeonworld reset [now]` | op 2 | show reset schedule / trigger a manual reset |
| `/dungeonworld nearest [radius]` | op 2 | bounded async extraction-zone search (default 32, max 100 chunks) |

## Notable fixes vs the original jar
- `spawn()` no longer throws `IllegalStateException` when the landing lodestone is missing: entry is refused with an actionable message and `/dungeonworld repair` rebuilds the platform.
- Missing portal apron or return spot → clear message / safe fallback instead of silent failure.
- `DungeonSpawnLimits` and the rest of the god-class internals were decompiled-and-preserved; `DungeonWorldCommands` owns the command tree.
- `WeeklyReset` keeps its path-escape guards and DST-aware scheduling; `/dungeonworld reset now` triggers it manually with the same player-return + restart-request flow. `requestNow()` stamps `completedAt=0` before halt so the next startup actually archives the dimension (1.0.0 restart-only bug fixed).
- `/dungeonworld nearest` replaces vanilla `/locate` for extraction zones: the search runs on the worldgen pool with a capped radius and replies on the server thread, because vanilla locate's unbounded synchronous scan stalled a fresh dimension for minutes. Prefer it on live servers.

## Dependencies
Required: When Dungeons Arise (`dungeons_arise`). Optional: Bosses'Rise (`block_factorys_bosses`), Born in Chaos, In Control.

Optional means optional: the Bosses'Rise and Born in Chaos structures (and the Born in Chaos chest loot) only load when that mod is installed, using NeoForge `neoforge:mod_loaded` load conditions. Without Born in Chaos the dungeon uses `dungeon_mix_without_born_in_chaos`, the same placement with only the When Dungeons Arise structures. Born in Chaos itself needs GeckoLib.

## Mixing in biomes from other mods
The dungeon's land is split into large regions, each with one of four built-in biomes. You can let regions use biomes from any mod instead, in two ways (both are combined):

**Config** (`config/dungeonworld-common.toml`):
```toml
[biomes]
	# Biome ids ("modid:biome") or biome tags ("#modid:tag")
	extraBiomes = ["biomesoplenty:lavender_field", "#c:is_jungle"]
	# Percent of land regions that use an extra biome (0 to 100)
	extraBiomeChance = 35
```

**Datapack or KubeJS**: add biomes to the biome tag `dungeonworld:extra_biomes`, for example in `data/dungeonworld/tags/worldgen/biome/extra_biomes.json`:
```json
{ "replace": false, "values": ["biomesoplenty:lavender_field", { "id": "terralith:moonlight_valley", "required": false }] }
```

How it behaves:
- An extra biome keeps the terrain shape of the built-in biome it replaces, so hills, forests and oceans stay where they were. Oceans are never replaced.
- Dungeon structures still spawn in extra-biome regions (they are checked as the built-in biome underneath), and overworld structures from other mods stay out, as before.
- Ground blocks in extra biomes use the dungeon's default surface (grass and dirt); trees, plants, ores and mob spawns come from the extra biome.
- Entries whose mod is missing are skipped with a warning in the log, and the world still loads. The log line `Dungeon World: mixing N extra biome(s)` lists what was picked up.
- Changes apply to chunks generated after a restart. Chunks that already exist keep their biome, so expect seams until the next weekly reset regenerates the dimension.

## Build
`./gradlew build` → `build/libs/dungeonworld-<version>.jar` (JDK 21).

## Server deployment
See `DEPLOYMENT.md` in the original update package: merge `config/dungeonworld-*.toml`, the `config/incontrol/` spawn rules, and `corpse.access.only_owner=false`; run a restart supervisor (`server-restart-loop.ps1`) before enabling the weekly reset.

## License

[MIT](LICENSE). This repository contains the mod only; the Rustic Craft modpack and server config are not included.
