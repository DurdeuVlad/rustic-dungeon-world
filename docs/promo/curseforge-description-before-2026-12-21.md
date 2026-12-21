<!-- CurseForge description of Dungeon World (project 1800797) as it was on 2026-12-21, before the marketing revamp. Blank lines normalized. -->
<!-- Old summary: "Timed dungeon expeditions with weekly world resets and extraction zones." Old gallery: empty. -->

# Dungeon World

Timed adventure expeditions through a shared dungeon dimension, for Minecraft 1.21.1 on NeoForge.

## How it works

An operator builds a crying-obsidian portal. Players use it to start an expedition into the dungeon dimension. Each expedition lasts one hour. After it ends, whether by finishing, running out of time, leaving or dying, the player has a four-hour cooldown before the next one.

The dimension has overworld-style terrain with its own biomes, structures from When Dungeons Arise, extraction zones and relic loot. Once a week the whole dimension is reset.

## Features

*   One-hour expeditions with a four-hour cooldown.
*   A shared dungeon dimension with its own biomes.
*   Structures from When Dungeons Arise. Bosses' Rise and Born in Chaos structures are used when those mods are installed.
*   Extraction zones and relic loot.
*   Adventure mode is enforced for players who are not operators.
*   Block and explosion protection inside the dimension.
*   A countdown HUD for the remaining expedition time.
*   Weekly world reset. The default is Monday 05:00, Europe/Bucharest. The reset time survives server restarts.

## Commands

| Command | Who | What it does |
| --- | --- | --- |
| <code>/dungeonworld</code> | anyone | Shows your status: remaining run, next run or ready |
| <code>/dungeonworld leave</code> | anyone | Ends your expedition early and returns you to the portal |
| <code>/dungeonworld portal</code> | op level 2 | Builds a 4x5 crying-obsidian portal 4 blocks north |
| <code>/dungeonworld resetcooldown [player]</code> | op level 2 | Clears a cooldown (yours by default) |
| <code>/dungeonworld end &lt;player&gt;</code> | op level 2 | Force-ends a running expedition |
| <code>/dungeonworld list</code> | op level 2 | Lists active expeditions and cooldowns |
| <code>/dungeonworld repair</code> | op level 2 | Rebuilds a missing landing platform |
| <code>/dungeonworld reset [now]</code> | op level 2 | Shows the reset schedule, or runs a reset now |
| <code>/dungeonworld nearest [radius]</code> | op level 2 | Searches for the nearest extraction zone (default 32, max 100 chunks) |

## Requirements

*   Minecraft 1.21.1 with NeoForge 21.1.248.
*   When Dungeons Arise (required).
*   Optional: Bosses' Rise, Born in Chaos, In Control.

## Notes

Dungeon World was previously called Rustic Dungeon World and was renamed in 1.1.0. The source repository was rebuilt from the compiled 1.0.0 release, and behavior was kept the same.

Source: [https://github.com/DurdeuVlad/rustic-dungeon-world](https://github.com/DurdeuVlad/rustic-dungeon-world) License: MIT

***

Found a bug, or have an idea for this mod? Tell us in the [Dwurdy Workshop Discord](https://discord.gg/JEEffxDDMW), where we maintain it. Developers, testers, 3D modellers and 2D artists are welcome, and any help is appreciated.

We also maintain: [Create: Contour](https://www.curseforge.com/minecraft/mc-mods/create-contour), [Dawnmine](https://www.curseforge.com/minecraft/mc-mods/dawnmine), [Dwurdy Sharks](https://www.curseforge.com/minecraft/mc-mods/dwurdy-sharks), [Gatehouse](https://www.curseforge.com/minecraft/mc-mods/gatehousemc), [HeapHammer](https://www.curseforge.com/minecraft/mc-mods/heaphammer), [ItemGraph](https://www.curseforge.com/minecraft/mc-mods/itemgraph), [Lifepath](https://www.curseforge.com/minecraft/mc-mods/lifepath), [Straja](https://www.curseforge.com/minecraft/mc-mods/straja).
