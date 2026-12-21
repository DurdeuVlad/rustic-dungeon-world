![Dungeon World](https://media.forgecdn.net/attachments/2449/406/banner-png.png)

**Dungeon World gives your server a shared raid dimension.** Players step through a portal, get one hour of real time in a world packed with When Dungeons Arise structures, and have to reach an extraction zone before the clock runs out. Then the portal makes them wait four hours. Once a week the whole dimension resets itself.

Most structure mods scatter dungeons across the overworld, where they get looted once and then sit empty. Dungeon World puts them in a separate dimension with a timer, a way out and a weekly wipe, so every week there is a fresh world to raid and a reason to go back.

## The expedition loop

| | |
|---|---|
| **Enter** | An operator builds a crying-obsidian portal in the overworld with `/dungeonworld portal`. Walking in starts your expedition. |
| **Raid** | You have one hour of real time, and the clock keeps running while you are offline. A HUD shows what is left. |
| **Extract** | Stand on an extraction pad for 60 seconds to return to your portal with what you found. Step off and the countdown starts over. |
| **Recover** | Finishing, running out of time, leaving early or dying all end the run. The portal then waits four hours before your next one. |

## A world built for raiding

- **58 dedicated biomes** with overworld-style terrain, from crimson and warped forests to deserts, badlands and basalt deltas, under an orange sky.
- **40 When Dungeons Arise structures,** about one every 24 chunks: Keep Kayra, the Mechanical Nest, Illager Fort, Coliseum, Thornborn Towers, the Heavenly Conqueror airship, Bandit Village, Plague Asylum and the rest.
- **5 Bosses' Rise structures** when Bosses' Rise is installed: Dragon Tower, Yeti Hideout, Kraken Ship, Sandworm Nest and Underworld Arena.
- **31 Born in Chaos structures** when Born in Chaos is installed: dark towers, observation towers, graves, clown caravans, the Firewell and the Infernal Pumpkin.
- **No vanilla structures,** and terrain features such as basalt columns are kept out of structure footprints so big dungeons generate whole.
- **Short days, long nights:** 5 minutes of daylight, then 30 minutes of night. Born in Chaos undead don't burn in the sun here.
- **Relic loot:** with RPG Series mods that provide relic tiers, every chest in the dimension gets extra rolls: tier 1 relics at 25%, tier 2 at 12%, tier 3 at 5% and tier 4 at 1%.

## Fresh every week

- The dimension resets on a schedule: terrain, loot, items and corpses. The default is Monday 05:00, Europe/Bucharest; day, hour and time zone are configurable.
- Players get warnings 5 minutes and 1 minute before, and everyone inside is returned to their entrance portal.
- The schedule runs on wall-clock time, so a crash or restart never skips a reset. Players who were offline during a reset are sent home when they log in.
- Operators can run a reset early with `/dungeonworld reset now`.

## For server owners and modpack makers

- **Protected world:** non-operators play in adventure mode inside the dimension, and blocks and explosions can't scar it. Ladders and scaffolding can still be placed for climbing.
- **Spawn caps:** mobs from the dimension's spawn rules are capped at 120 in total and 40 near any player. Optional In Control rules can drive spawning on the surface.
- **Tunable:** run length (default 1 hour) and cooldown (default 4 hours) are config values.
- **Safe on live servers:** `/dungeonworld nearest` finds extraction zones off the main thread with a capped radius, instead of vanilla `/locate`, which can freeze a fresh dimension for minutes.

| Command | Who | What it does |
| --- | --- | --- |
| `/dungeonworld` | anyone | Your status: time left, time until your next run, or ready |
| `/dungeonworld leave` | anyone | End your expedition early and return to your portal |
| `/dungeonworld portal` | op 2 | Build a 4x5 crying-obsidian portal 4 blocks north of you |
| `/dungeonworld list` | op 2 | Active expeditions and cooldowns |
| `/dungeonworld end <player>` | op 2 | Force-end an expedition |
| `/dungeonworld resetcooldown [player]` | op 2 | Clear a cooldown |
| `/dungeonworld repair` | op 2 | Rebuild a missing landing platform |
| `/dungeonworld reset [now]` | op 2 | Show the reset schedule, or reset now |
| `/dungeonworld nearest [radius]` | op 2 | Find the nearest extraction zone (default 32, max 100 chunks) |

## Requirements

- Minecraft **1.21.1**, NeoForge **21.1.248+**, Java 21
- [When Dungeons Arise](https://www.curseforge.com/minecraft/mc-mods/when-dungeons-arise) (required)
- Optional: Bosses' Rise, Born in Chaos, In Control
- The weekly reset needs a dedicated server with a restart wrapper or a panel that restarts the server automatically.

Install on the server and on every client (the client shows the expedition timer).

Dungeon World was called Rustic Dungeon World before 1.1.0. It was built for the RusticCraft 2 server.

## Links

- Source: [github.com/DurdeuVlad/rustic-dungeon-world](https://github.com/DurdeuVlad/rustic-dungeon-world)
- Issues: [github.com/DurdeuVlad/rustic-dungeon-world/issues](https://github.com/DurdeuVlad/rustic-dungeon-world/issues)
- License: MIT

***

Found a bug, or have an idea for this mod? Tell us in the [Dwurdy Workshop Discord](https://discord.gg/JEEffxDDMW), where we maintain it. Developers, testers, 3D modellers and 2D artists are welcome, and any help is appreciated.

We also maintain: [Create: Contour](https://www.curseforge.com/minecraft/mc-mods/create-contour), [Dawnmine](https://www.curseforge.com/minecraft/mc-mods/dawnmine), [Dwurdy Sharks](https://www.curseforge.com/minecraft/mc-mods/dwurdy-sharks), [Gatehouse](https://www.curseforge.com/minecraft/mc-mods/gatehousemc), [HeapHammer](https://www.curseforge.com/minecraft/mc-mods/heaphammer), [ItemGraph](https://www.curseforge.com/minecraft/mc-mods/itemgraph), [Lifepath](https://www.curseforge.com/minecraft/mc-mods/lifepath), [Straja](https://www.curseforge.com/minecraft/mc-mods/straja).
