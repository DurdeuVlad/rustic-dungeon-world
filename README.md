# Dungeon World

Timed expeditions into a shared dungeon dimension, for Minecraft 1.20.1 on Forge 47.1.10 or later (NeoForge 47.1.106 works too, except beside Bosses'Rise 2.1.2, which does not start there). Needs When Dungeons Arise.

This is the 1.20.1 branch (`ver/1.20.1`). Minecraft 1.21.1 on NeoForge lives on `master`.

Formerly "Rustic Dungeon World" (renamed in 1.1.0). This repository was rebuilt from the compiled `rustic-dungeon-world-1.0.0.jar`, decompiled with CFR 0.152 and refactored since.

## How it plays
1. Craft a **portal kit** (6 crying obsidian, 2 eyes of ender, 1 diamond) and use it on open ground in the Overworld. Operators can also use `/dungeonworld portal`.
2. Walk in. You have one hour of real time in a dimension full of dungeons, and the timer keeps running while you are offline.
3. Follow the pointer under the timer to an **extraction zone** and stand on the green pad for 60 seconds. You return to your portal and wait only half the cooldown.
4. Leaving with `/dungeonworld leave`, dying or running out of time ends the expedition too, with the full four hour cooldown.
5. Every week the whole dimension is regenerated.

All of this can be changed, see [Settings](#settings).

## Commands
| Command | Who | What |
|---|---|---|
| `/dungeonworld` | anyone | own status (remaining run / next run / ready) |
| `/dungeonworld leave` | anyone | end your expedition early, return to your portal |
| `/dungeonworld portal` | op 2 | build a 4x5 portal 4 blocks north |
| `/dungeonworld resetcooldown [player]` | op 2 | clear a cooldown (self by default) |
| `/dungeonworld end <player>` | op 2 | force-end a running expedition |
| `/dungeonworld list` | op 2 | active expeditions and cooldowns |
| `/dungeonworld repair` | op 2 | rebuild the arrival platform |
| `/dungeonworld config ...` | op 2 | show and change every setting, see below |
| `/dungeonworld reset [now]` | op 2 | show the reset schedule, or reset at the next start |
| `/dungeonworld nearest [radius]` | op 2 | nearest extraction zone (default 160, max 512 chunks) |

Use `nearest` instead of vanilla `/locate`: it searches a little per tick, while `/locate` can stall a fresh dimension for minutes.

## Settings
Nearly everything can be changed without touching code, in the file or in the game:

```
/dungeonworld config                                    every setting, the changed ones in yellow
/dungeonworld config list players                       one group
/dungeonworld config get deathCooldownPercent           what it does, its default and when a change applies
/dungeonworld config set players.keepInventoryOnDeath true
/dungeonworld config add blocks.breakableBlocks #forge:ores
/dungeonworld config remove blocks.placeableBlocks minecraft:scaffolding
/dungeonworld config reset sky.dayColor                 back to the default
```

Changes are saved to the file at once and the answer says when they apply. It works from the console and command blocks too. After editing a file by hand, restart the server: Forge misses some edits while it runs.

**Modpack makers:** ship the files below in your pack's `config` folder. They only need the lines you change; the game fills in the rest. An update never changes a setting you left alone.

### `config/dungeonworld-common.toml` (server)

| Setting | Default | What |
|---|---|---|
| `runSeconds` | 3600 | length of an expedition |
| `cooldownSeconds` | 14400 | wait before the next one |
| `extractionSeconds` | 60 | time to stand on an extraction pad |
| `extractionRadiusBlocks` | 3 | how far from the middle of the pad counts |
| `extractionCooldownPercent` | 50 | share of the cooldown charged after extracting |
| `deathCooldownPercent` | 100 | the same after dying |
| `leaveCooldownPercent` | 100 | the same after leaving early |
| `timeoutCooldownPercent` | 100 | the same when the time runs out |
| `showExtractionHint` | true | pointer to the nearest extraction zone |
| `portalKits` | true | players may use portal kits |
| `protectDungeon` | true | the dungeon can't be changed, except for what `[blocks]` allows |
| `blocks.adventureMode` | true | adventure mode during the expedition |
| `blocks.placeableBlocks` | ladder, scaffolding | blocks players can place |
| `blocks.breakableBlocks` | none | blocks players can break |
| `blocks.explosionsBreakBlocks` | false | explosions destroy blocks |
| `players.pvp` | true | players can hurt each other, if the server allows it |
| `players.keepInventoryOnDeath` | false | keep items and experience after dying in the dungeon |
| `players.blockedCommands` | none | commands players can't use in the dungeon, such as `home` or `tpa` |
| `mobs.healthPercent` | 100 | health of monsters |
| `mobs.damagePercent` | 100 | damage monsters deal to players |
| `mobs.burnInDaylight` | false | undead burn by day |
| `mobs.taggedMobLimit` | 120 | most monsters with the tag `rustic_dungeon_free_spawn` (for In Control rules), -1 for no limit |
| `mobs.nearbyTaggedMobLimit` | 40 | the same near one spot |
| `mobs.nearbyBlocks` | 96 | how far "near" reaches |
| `relics.enabled` | true | relics of RPG Series mods in dungeon chests |
| `relics.tier1Percent` | 25 | chance per chest |
| `relics.tier2Percent` | 12 | chance per chest |
| `relics.tier3Percent` | 5 | chance per chest |
| `relics.tier4Percent` | 1 | chance per chest |
| `sky.daySeconds` | 300 | length of the day |
| `sky.nightSeconds` | 1800 | length of the night |
| `sky.dayColor` | `#FF8C24` | sky by day |
| `sky.nightColor` | `#38060C` | sky at night |
| `structures.blockedStructures` | vanilla | structures that never generate; add a dungeon to leave it out |
| `structures.blockedFeatures` | wells, fossils | smaller things that never generate |
| `commands.onStart` | none | commands the server runs when an expedition starts |
| `commands.onExtract` | none | after extracting, for example `give %player% minecraft:diamond 2` |
| `commands.onDeath` | none | after dying |
| `commands.onTimeout` | none | when the time ran out |
| `commands.onLeave` | none | after leaving early |
| `biomes.extraBiomes` | none | see "Mixing in biomes" below |
| `biomes.extraBiomeChance` | 35 | see "Mixing in biomes" below |

Lists of blocks and structures take ids (`minecraft:ladder`), tags (`#forge:ores`), everything of a mod (`minecraft:*`) and everything (`*`).

### `config/dungeonworld-reset.toml` (server)
In the command these start with `reset.`, such as `reset.everyDays`.

| Setting | Default | What |
|---|---|---|
| `enabled` | true | reset the dungeon on a schedule |
| `everyDays` | 7 | days from one reset to the next |
| `day` | MONDAY | day of the week the resets are counted from |
| `hour` | 5 | hour of the day |
| `timezone` | `system` | time zone of the server, or a name such as `Europe/Bucharest` |
| `whenDue` | `NEXT_RESTART` | `NEXT_RESTART`: the reset happens the next time the server starts after the set time. `STOP_SERVER`: players are warned, returned to their portals, and the server stops. Use it only if something starts the server again by itself. |
| `warningMinutes` | 5, 1 | when players are warned, with `STOP_SERVER` |
| `keepBackups` | 2 | old dungeons that are kept |

### `config/dungeonworld-messages.toml` (server)
Every line the mod sends to players. Leave one empty for the normal text in the language of the player, or write your own, with colors: `respawned = "&cYou died. &7Better luck next time."`. In the command they start with `messages.`.

### `config/dungeonworld-client.toml` (each player)
`hudAnchor` (`BOTTOM`, `TOP`, `HIDDEN`), `hudOffset`, `hudPointer`, `hudTimeColor`, `hudWarningSeconds`, `hudWarningColor` and `hudPointerColor`.

### With datapacks or KubeJS
- Price of the portal kit: recipe `dungeonworld:portal_kit`.
- How often dungeons appear: `spacing` in `data/dungeonworld/worldgen/structure_set/`.
- Monsters: `data/dungeonworld/forge/biome_modifier/`.

### Permissions
With LuckPerms or a similar mod you can use these nodes. Without one, everyone has the first two and operators (level 2) have the rest.

| Node | What |
|---|---|
| `dungeonworld.enter` | walk through a dungeon portal |
| `dungeonworld.leave` | `/dungeonworld leave` |
| `dungeonworld.portal`, `.resetcooldown`, `.end`, `.list`, `.repair`, `.reset`, `.nearest`, `.config` | the command of that name |
| `dungeonworld.bypass` | not bound by the block protection and blocked commands; can visit in creative or spectator mode without an expedition |

## Dependencies
Required: When Dungeons Arise (`dungeons_arise`) 2.1.57 or later. Optional: Bosses'Rise (`block_factorys_bosses`), Born in Chaos, In Control.

Optional means optional: the Bosses'Rise and Born in Chaos structures only load when that mod is installed, using Forge `forge:mod_loaded` load conditions. Forge before 47.2.5 reads a file before it checks those conditions, so a built-in datapack also hides the files of a missing mod. Without Born in Chaos the dungeon uses `dungeon_mix_without_born_in_chaos`, the same placement with only the When Dungeons Arise structures. Born in Chaos itself needs GeckoLib. Structures that an older version of these mods does not have yet are switched off by a built-in datapack (`src/main/resources/compat`).

## Mixing in biomes from other mods
The dungeon's land is split into large regions, each with one of four built-in biomes. You can let regions use biomes from any mod instead, in two ways (both are combined):

**Config** (`config/dungeonworld-common.toml`):
```toml
[biomes]
	# Biome ids ("modid:biome") or biome tags ("#modid:tag")
	extraBiomes = ["biomesoplenty:lavender_field", "#minecraft:is_jungle"]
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
- A biome that lists its features in a conflicting order (the "Feature order cycle found" crash) is skipped with a warning.
- Changes apply to chunks generated after a restart. Chunks that already exist keep their biome, so expect seams until the next weekly reset regenerates the dimension.

## Differences from the 1.21.1 version
- When Dungeons Arise has no Mining Complex and no Kisegi Sanctuary for 1.20.1. The Small Prairie House takes their place, so 39 of its structures appear.
- There is no settings screen in the mod list. Edit the files in `config/` instead.
- Armadillos and bogged do not exist in 1.20.1; more skeletons spawn instead of bogged when Born in Chaos is missing.

## Build
`./gradlew build` → `build/libs/dungeonworld-<version>+mc1.20.1-forge.jar` (JDK 17). Release tags on this branch are `v<version>-mc1.20.1`.

`tools/ci/boot_server.py` runs one of those combinations on your own machine.

`.github/workflows/compat.yml` boots real servers with 8 combinations of mods and generates part of the dungeon on each.

## Credits

**DomnInjiner** was the first developer of Dungeon World and built the foundation of the mod, before Dwurdy took over development.

## License

[MIT](LICENSE). This repository contains the mod only; the Rustic Craft modpack and server config are not included.
