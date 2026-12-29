---
title: Add your own biomes
description: Mix biomes of any mod into the land of the dungeon.
keywords: [biome, terralith, biomes o plenty, oh the biomes, extrabiomes, tag, kubejs, land]
---

The land is made of large pieces, each with one of [four biomes](../world/land.md). Some of them can get a biome of another mod.

## In the settings

```toml
[biomes]
    extraBiomes = ["biomesoplenty:lavender_field", "#c:is_jungle"]
    extraBiomeChance = 35
```

`extraBiomeChance` is how many percent of the pieces get one of your biomes. The list takes ids and tags.

## With a data pack or KubeJS

Add them to the biome tag `dungeonworld:extra_biomes`, in `data/dungeonworld/tags/worldgen/biome/extra_biomes.json`:

```json
{
  "replace": false,
  "values": [
    "biomesoplenty:lavender_field",
    { "id": "terralith:moonlight_valley", "required": false }
  ]
}
```

Both ways work together.

## What to expect

- Trees, plants, ores and monsters come from your biome. The ground is grass and dirt.
- Hills and coasts stay where they were. The sea is never replaced.
- Dungeons stand there too, villages and other normal buildings do not.
- If a mod is missing, its biome is skipped and the world still loads. The log says `Dungeon World: mixing N extra biome(s)`.
- It counts after a restart, for new land. You see hard edges to old land until the next [reset](../servers/reset.md#reset-now).
