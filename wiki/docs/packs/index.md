---
title: For modpack makers
description: Ship your own rules, and know which mods fit.
keywords: [modpack, pack, include, license, compatible, config, defaults, tested]
---

You may include Dungeon World in any pack, public or private, without asking.

## Ship your settings

Put these files into the `config` folder of your pack. They only need the lines you change. The game fills in the rest, and an update never touches a setting you left alone.

- `config/dungeonworld-common.toml`
- `config/dungeonworld-reset.toml`
- `config/dungeonworld-messages.toml`

For example, a pack with shorter waits where players may mine ores:

```toml
cooldownSeconds = 3600

[blocks]
    breakableBlocks = ["#c:ores"]
```

On Minecraft 1.20.1 the tag is `#forge:ores`. All names are on [All settings](../servers/settings.md).

## Mods that add something

| Mod | What it adds |
|---|---|
| When Dungeons Arise | The [dungeons](../world/dungeons.md). Required |
| Bosses' Rise | 5 buildings with bosses |
| Born in Chaos | 31 buildings, and its monsters in place of the normal ones |
| RPG Series, the mods with relics | [Relics](../world/loot.md#relics) in the chests |
| In Control | Your own rules for monsters outside |
| Any biome mod | [More kinds of land](biomes.md) |

On Forge 1.20.1 Bosses' Rise 2.1.2 does not start on NeoForge 47.1.106. Use Forge there.

## Own monsters with In Control

Give monsters the tag `rustic_dungeon_free_spawn` in your rules. Dungeon World then counts them, and stops at 120 in the whole dungeon and 40 around one spot. [Change the limits](../servers/settings.md#mobs-taggedmoblimit).

## How it is tested

Every change starts real servers with 11 combinations of these mods, Terralith, Tectonic and Oh The Biomes We've Gone, and makes a part of the dungeon on each.
