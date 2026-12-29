---
title: When something is wrong
description: The problems owners report, and what to do.
keywords: [problem, broken, stuck, lag, freeze, landing platform missing, crash, log, unavailable]
---

## "The dungeon landing platform is missing"

```text
/dungeonworld repair
```

If that says that the area is still being generated, wait a few seconds and type it again.

## "The dungeon dimension is unavailable"

The world started without the mod, or a data pack replaced the dimension. Restart the server with Dungeon World and When Dungeons Arise installed, and look into the log for the first error.

## A player is stuck

`/dungeonworld end <player>` brings them home, and `/dungeonworld resetcooldown <player>` ends their wait. A player can also type `/dungeonworld leave`.

## The reset did not come

`/dungeonworld reset` tells you why. With the normal setting it waits for a **restart**. See [Schedule the reset](reset.md). In single player there is no schedule.

## A setting changes nothing

`/dungeonworld config get <setting>` says when it applies. Structures and biomes only count for land that nobody has seen yet. To see them everywhere, [reset the dungeon](reset.md#reset-now).

Colours of the sky and blocks that players may break need version 1.4.0 or newer on the computer of the player.

## The server is slow while players explore

New land has to be made, and big dungeons are a lot of work. Fewer players at once, or a smaller view distance, helps. The dungeon is about twice as fast to make since 1.3.0, so update if you are older.

## Still wrong?

Tell us on [GitHub](https://github.com/DurdeuVlad/rustic-dungeon-world/issues) or in the [Dwurdy Workshop Discord](https://discord.gg/JEEffxDDMW). Send `logs/latest.log` and the version of the mod.
