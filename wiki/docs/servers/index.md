---
title: Set it up
description: Install two mods, place one portal, done.
keywords: [install, setup, requirements, java, neoforge, forge, dedicated server, dependency]
---

| | Minecraft 1.21.1 | Minecraft 1.20.1 |
|---|---|---|
| Loader | NeoForge 21.1.172 or newer | Forge 47.1.10 or newer |
| Java | 21 | 17 |
| Required | When Dungeons Arise 2.1.64 or newer | When Dungeons Arise 2.1.57 or newer |
| Optional | Bosses' Rise, Born in Chaos, In Control | the same |

**Players need the mods too.** Dungeon World draws the timer and the pointer on their screen.

## Three steps

1. Put [Dungeon World](https://www.curseforge.com/minecraft/mc-mods/dungeon-world) and [When Dungeons Arise](https://www.curseforge.com/minecraft/mc-mods/when-dungeons-arise) into `mods`, on the server and on every computer.
2. Start the server. Stand where the portal should be, with free space to the north, and type:

    ```text
    /dungeonworld portal
    ```

    A portal appears 4 blocks north of you.
3. Wait a moment. The place where players arrive is made in the background, without stopping the server.

Players can also [craft portals](../raid/portal.md). If only yours should exist:

```text
/dungeonworld config set portalKits false
```

## Decide three things

- **How long?** One hour inside and four hours of waiting is made for a public server. For a small group, shorter waits are more fun: [Make it your own](recipes.md).
- **When does it reset?** Every Monday from 05:00, at the next restart. [Schedule the reset](reset.md).
- **What about `/tpa` and `/home`?** Nobody can teleport out of the dungeon, but teleports inside it work, for example to a friend who already stands on the pad. [Block them](recipes.md#no-shortcuts) if you want everybody to walk.

## In single player

The same, without a server. Open the world with cheats if you want to use the staff commands.
