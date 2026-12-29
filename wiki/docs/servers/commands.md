---
title: Staff commands
description: All commands for operators.
keywords: [admin, operator, command, reset cooldown, end, list, repair, nearest, console]
---

You need operator level 2, or the [permission](permissions.md). They work from the console too, except `portal` and `nearest`, which need a place to start from.

| Command | What it does |
|---|---|
| `/dungeonworld portal` | Builds a portal for free, 4 blocks north of you |
| `/dungeonworld list` | Who is inside, who is waiting, and how long |
| `/dungeonworld end <player>` | Ends an expedition and brings the player home. They wait the full time |
| `/dungeonworld resetcooldown [player]` | Ends the wait of a player, or your own |
| `/dungeonworld nearest [radius]` | Finds the nearest extraction zone. The radius is in chunks: normally 160, at most 512 |
| `/dungeonworld repair` | Builds the arrival platform again |
| `/dungeonworld reset` | Shows when the next reset is |
| `/dungeonworld reset now` | Resets at the next start |
| `/dungeonworld config` | [All settings](settings.md) |

Do not use `/locate` in the dungeon. In a new world it can freeze the server for minutes. `/dungeonworld nearest` does the same job without that.

## Look around without an expedition

In creative or spectator mode, operators can visit the dungeon freely. There is no clock and no wait:

```text
/execute in dungeonworld:dungeon run tp @s ~ 150 ~
```
