![Dungeon World](https://media.forgecdn.net/attachments/2500/225/banner-png.png)

**Dungeon World gives your pack a raid dimension.** Craft a portal, step through, and you get one hour of real time in a world packed with When Dungeons Arise structures. Reach an extraction zone before the clock runs out and your next run comes sooner. Once a week the whole dimension resets itself. It works on servers and in single player.

Most structure mods scatter dungeons across the overworld, where they get looted once and then sit empty. Dungeon World puts them in a separate dimension with a timer, a way out and a weekly wipe, so every week there is a fresh world to raid and a reason to go back.

## The expedition loop

| | |
|---|---|
| **Enter** | Craft a portal kit (6 crying obsidian, 2 eyes of ender, 1 diamond) and place your portal anywhere in the Overworld. Walking in starts your expedition. Break the frame to take the kit with you. |
| **Raid** | You have one hour of real time, and the clock keeps running while you are offline. The HUD shows what is left, and which way the nearest extraction zone is. |
| **Extract** | Stand on an extraction pad for 60 seconds to return to your portal with what you found, and wait only half as long for the next run. Step off and the countdown starts over. |
| **Recover** | Running out of time, leaving early or dying ends the run too. The portal then waits the full four hours before your next one. |

## A world built for raiding

- **58 dedicated biomes** with overworld-style terrain, from crimson and warped forests to deserts, badlands and basalt deltas, under an orange sky.
- **40 When Dungeons Arise structures,** about one every 24 chunks: Keep Kayra, the Mechanical Nest, Illager Fort, Coliseum, Thornborn Towers, the Heavenly Conqueror airship, Bandit Village, Plague Asylum and the rest.
- **5 Bosses' Rise structures** when Bosses' Rise is installed: Dragon Tower, Yeti Hideout, Kraken Ship, Sandworm Nest and Underworld Arena.
- **31 Born in Chaos structures** when Born in Chaos is installed: dark towers, observation towers, graves, clown caravans, the Firewell and the Infernal Pumpkin.
- **No vanilla structures,** and terrain features such as basalt columns are kept out of structure footprints so big dungeons generate whole.
- **Short days, long nights:** 5 minutes of daylight, then 30 minutes of night. Born in Chaos undead don't burn in the sun here.
- **Relic loot:** with RPG Series mods that provide relic tiers, every chest in the dimension gets extra rolls: tier 1 relics at 25%, tier 2 at 12%, tier 3 at 5% and tier 4 at 1%.

## Fresh every week

- The dimension resets on a schedule: terrain, loot, items and corpses. The default is Monday 05:00 in the server's time zone; day, hour and time zone are configurable.
- By default the reset happens at the next restart after that time, so it never stops your server. If your host restarts the server by itself, one setting makes the reset happen on time, with warnings 5 minutes and 1 minute before.
- A crash or restart never skips a reset. Players who were inside go back to their portal without a cooldown, also when they were offline.
- `/dungeonworld reset now` schedules one early, in single player too. The last two dungeons are kept as backups.

## For server owners and modpack makers

- **Protected world:** non-operators play in adventure mode inside the dimension, and blocks and explosions can't scar it. Ladders and scaffolding can still be placed for climbing.
- **Spawn caps:** mobs from the dimension's spawn rules are capped at 120 in total and 40 near any player. Optional In Control rules can drive spawning on the surface.
- **Tunable:** 50 settings, in files and as commands, see below. The portal recipe is a normal recipe you can override.
- **Your biomes, if you like:** mix biomes from Terralith, Oh The Biomes We've Gone or any other mod into the dungeon, by config or biome tag.
- **Tested beside other mods:** every change boots real servers with 11 mod combinations, from the oldest supported versions to the newest.
- **Gentle on the server:** the arrival area generates in the background, and `/dungeonworld nearest` finds extraction zones without the freeze that vanilla `/locate` causes.

## Make it your own, without code

Every server setting is a line in `config/dungeonworld-common.toml` and a command: `/dungeonworld config` lists them all, explains each one and changes it while the server runs. The defaults play like the dungeon described above.

| | |
|---|---|
| **Blocks** | Which blocks players can place and break, adventure mode, explosions |
| **Risk** | Wait after extracting, dying, leaving and running out of time, each on its own; keep inventory; PvP |
| **Rewards** | Commands the server runs at the start and for each way an expedition ends: money, experience, crates, announcements |
| **Fair play** | Block commands such as `/home` and `/tpa` in the dungeon |
| **Monsters** | Health, damage, burning in daylight, limits |
| **World** | Leave out dungeons you don't want, add biomes, length of day and night, sky colors, relic chances |
| **Reset** | Every day, every week or every N days, with your own warning times |
| **Texts** | Reword every message in `config/dungeonworld-messages.toml`, with colors |
| **Permissions** | Nodes for LuckPerms and similar mods |

**Modpack makers:** put these files in your pack's `config` folder with just the lines you change. Updates never touch a setting you left alone. The [README](https://github.com/DurdeuVlad/rustic-dungeon-world#settings) lists every key.

| Command | Who | What it does |
| --- | --- | --- |
| `/dungeonworld` | anyone | Your status: time left, time until your next run, or ready |
| `/dungeonworld leave` | anyone | End your expedition early and return to your portal |
| `/dungeonworld portal` | op 2 | Build a portal for free, 4 blocks north of you |
| `/dungeonworld config` | op 2 | Show and change every setting |
| `/dungeonworld list` | op 2 | Active expeditions and cooldowns |
| `/dungeonworld end player` | op 2 | Force-end an expedition |
| `/dungeonworld resetcooldown [player]` | op 2 | Clear a cooldown |
| `/dungeonworld repair` | op 2 | Rebuild the arrival platform |
| `/dungeonworld reset [now]` | op 2 | Show the reset schedule, or reset at the next start |
| `/dungeonworld nearest [radius]` | op 2 | Find the nearest extraction zone (default 160, max 512 chunks) |

## Requirements

- Minecraft **1.21.1**: NeoForge **21.1.172+**, Java 21, [When Dungeons Arise](https://www.curseforge.com/minecraft/mc-mods/when-dungeons-arise) 2.1.64 or later (required)
- Minecraft **1.20.1**: Forge **47.1.10+**, Java 17, [When Dungeons Arise](https://www.curseforge.com/minecraft/mc-mods/when-dungeons-arise) 2.1.57 or later (required). 39 of its structures appear here instead of 40.
- Optional: Bosses' Rise, Born in Chaos, In Control

Install on the server and on every client (the client shows the timer and the pointer).

Dungeon World was called Rustic Dungeon World before 1.1.0. It was built for the RusticCraft 2 server.

## Credits

**DomnInjiner** was the first developer of Dungeon World and built the foundation of the mod, before Dwurdy took over development.

## Links

- Source: [github.com/DurdeuVlad/rustic-dungeon-world](https://github.com/DurdeuVlad/rustic-dungeon-world)
- Issues: [github.com/DurdeuVlad/rustic-dungeon-world/issues](https://github.com/DurdeuVlad/rustic-dungeon-world/issues)
- License: MIT
- Modpacks: free to include in any modpack, public or private. No need to ask.

***

Found a bug, or have an idea for this mod? Tell us in the [Dwurdy Workshop Discord](https://discord.gg/JEEffxDDMW), where we maintain it. Developers, testers, 3D modellers and 2D artists are welcome, and any help is appreciated.

We also maintain: [Create: Contour](https://www.curseforge.com/minecraft/mc-mods/create-contour), [Dawnmine](https://www.curseforge.com/minecraft/mc-mods/dawnmine), [Dwurdy Sharks](https://www.curseforge.com/minecraft/mc-mods/dwurdy-sharks), [Gatehouse](https://www.curseforge.com/minecraft/mc-mods/gatehousemc), [HeapHammer](https://www.curseforge.com/minecraft/mc-mods/heaphammer), [ItemGraph](https://www.curseforge.com/minecraft/mc-mods/itemgraph), [Lifepath](https://www.curseforge.com/minecraft/mc-mods/lifepath), [Straja](https://www.curseforge.com/minecraft/mc-mods/straja).
