---
title: Rewards and penalties
description: Let the server run commands when an expedition starts or ends.
keywords: [reward, money, economy, crate, command, onextract, ondeath, announce, player name]
---

The server can run commands of your choice at five moments:

| Setting | When |
|---|---|
| `commands.onStart` | A player walks in |
| `commands.onExtract` | A player extracts |
| `commands.onDeath` | A player dies in the dungeon |
| `commands.onTimeout` | The hour is over |
| `commands.onLeave` | A player leaves early |

`%player%` becomes the name of the player, `%uuid%` their id.

## Examples

Two diamonds for everybody who makes it out:

```text
/dungeonworld config add commands.onExtract give %player% minecraft:diamond 2
```

Tell the whole server:

```text
/dungeonworld config add commands.onDeath say %player% did not make it out.
```

Your economy or crate mod works the same way, with its own command.

!!! warning "Who may change these"
    These commands run with the rights of the server. So you need that operator level to change them, not only the permission for `/dungeonworld config`.
