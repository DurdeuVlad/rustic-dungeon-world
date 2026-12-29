---
title: All settings
description: Every setting of the server, with its default and what it does.
keywords: [config, configuration, toml, options, dungeonworld-common, default]
---

Change them in the game, from the console or in the file. Nothing needs a restart unless the answer says so.

```text
/dungeonworld config
/dungeonworld config list mobs
/dungeonworld config get deathCooldownPercent
/dungeonworld config set deathCooldownPercent 200
/dungeonworld config reset deathCooldownPercent
```

Lists have two commands of their own:

```text
/dungeonworld config add blocks.breakableBlocks minecraft:cobweb
/dungeonworld config remove blocks.placeableBlocks minecraft:scaffolding
```

They take ids (`minecraft:ladder`), tags (`#c:ores`), a whole mod (`minecraft:*`) or everything (`*`).

| File in `config` | What is in it |
|---|---|
| `dungeonworld-common.toml` | Everything on this page except the reset |
| `dungeonworld-reset.toml` | [The reset](#reset) |
| `dungeonworld-messages.toml` | Every text players see |
| `dungeonworld-client.toml` | [The timer on the screen](../raid/commands.md#move-or-hide-the-timer), for each player |

## The expedition { #time }

{{ settings("expedition") }}

## Blocks { #blocks }

{{ settings("blocks") }}

## Players { #players }

{{ settings("players") }}

## Monsters { #monsters }

{{ settings("mobs") }}

## Relics { #relics }

{{ settings("relics") }}

## Day, night and sky { #sky }

{{ settings("sky") }}

## Structures { #structures }

{{ settings("structures") }}

## Commands { #commands }

More on [Rewards and penalties](rewards.md).

{{ settings("commands") }}

## Biomes { #biomes }

{{ settings("biomes") }}

## The reset { #reset }

In the file `dungeonworld-reset.toml` these stand without `reset.` in front.

{{ settings("reset") }}
