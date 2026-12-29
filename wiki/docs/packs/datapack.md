---
title: Change it with a data pack
description: The price of the portal, how close dungeons stand, and which monsters appear.
keywords: [datapack, kubejs, recipe, spacing, more dungeons, structure set, biome modifier, spawn, json]
---

These parts are normal data files. A data pack with the same path replaces them, and KubeJS can do the same.

| What | File |
|---|---|
| Price of the portal kit | `data/dungeonworld/recipe/portal_kit.json` |
| How often dungeons appear | `data/dungeonworld/worldgen/structure_set/dungeon_mix.json` |
| How often bosses appear | `data/dungeonworld/worldgen/structure_set/block_factorys_bosses.json` |
| How often extraction zones appear | `data/dungeonworld/worldgen/structure_set/extraction_zone.json` |
| Monsters outside | `data/dungeonworld/neoforge/biome_modifier/vanilla_monsters.json` and `born_in_chaos_monsters.json` |

On Minecraft 1.20.1 the folder of the recipe is `recipes`, and the monsters are in `forge/biome_modifier`.

## More dungeons, or fewer

In a structure set, `spacing` is the average distance in chunks and `separation` the smallest. `spacing` has to be the larger one.

| | Spacing | Separation |
|---|---|---|
| Dungeons | 24 | 10 |
| Bosses | 40 | 16 |
| Extraction zones | 64 | 32 |

Without Born in Chaos the dungeons come from `dungeon_mix_without_born_in_chaos.json`. Change both files if your pack should work either way.

Copy the original files from the [source](https://github.com/DurdeuVlad/rustic-dungeon-world/tree/master/src/main/resources/data/dungeonworld), change the numbers, and [reset the dungeon](../servers/reset.md#reset-now).
