---
title: Make it your own
description: Ready commands for the changes owners ask for most.
keywords: [customize, configure, keep inventory, home, tpa, block commands, difficulty, easy, hard, pvp, break blocks, mining, shorter cooldown]
---

Copy, paste, done. Everything here is also a line in `config/dungeonworld-common.toml`, and every change is saved at once.

## Shorter waits for a small group

Half an hour of waiting, and none after an extraction:

```text
/dungeonworld config set cooldownSeconds 1800
/dungeonworld config set extractionCooldownPercent 0
```

## No shortcuts

Nobody can teleport out of the dungeon. Inside it, `/tpa` to a friend at the exit works, and so does `/home` if a home was set there. To stop that:

```text
/dungeonworld config add players.blockedCommands home
/dungeonworld config add players.blockedCommands tpa
/dungeonworld config add players.blockedCommands spawn
```

`*` blocks every command. `/dungeonworld leave` always works, so nobody gets stuck.

## Dying hurts less

Players keep items and experience:

```text
/dungeonworld config set players.keepInventoryOnDeath true
```

Slots of other mods, such as Curios, follow the rules of that mod.

## Dying hurts more

Eight hours instead of four:

```text
/dungeonworld config set deathCooldownPercent 200
```

## Let players mine ores

On NeoForge 1.21.1:

```text
/dungeonworld config add blocks.breakableBlocks #c:ores
```

On Forge 1.20.1:

```text
/dungeonworld config add blocks.breakableBlocks #forge:ores
```

Players need version 1.4.0 or newer themselves for this.

## Let players place torches

```text
/dungeonworld config add blocks.placeableBlocks minecraft:torch
```

## Stronger monsters

One and a half times the health, twice the damage:

```text
/dungeonworld config set mobs.healthPercent 150
/dungeonworld config set mobs.damagePercent 200
```

It counts for monsters that appear from now on.

## No fighting between players

```text
/dungeonworld config set players.pvp false
```

## Leave out a dungeon

```text
/dungeonworld config add structures.blockedStructures dungeonworld:dungeons_arise_plague_asylum
```

Another one takes its place, in land that nobody has seen yet. Type `dungeonworld:` and press Tab to see the names.

## A blue sky

```text
/dungeonworld config set sky.dayColor #4FA8FF
```

## Your own words

Every message to players can be changed, with colours:

```text
/dungeonworld config list messages
/dungeonworld config set messages.respawned &cYou died. &7Better luck next time.
```

## Back to normal

```text
/dungeonworld config reset cooldownSeconds
```
