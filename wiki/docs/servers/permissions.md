---
title: Permissions
description: The nodes for LuckPerms and similar mods.
keywords: [luckperms, permission, node, rank, vip, bypass]
---

Without a permission mod, everybody has the first two, and operators from level 2 have the rest.

| Permission | Allows |
|---|---|
| `dungeonworld.enter` | Walking through a dungeon portal |
| `dungeonworld.leave` | `/dungeonworld leave` |
| `dungeonworld.portal` | `/dungeonworld portal` |
| `dungeonworld.list` | `/dungeonworld list` |
| `dungeonworld.end` | `/dungeonworld end` |
| `dungeonworld.resetcooldown` | `/dungeonworld resetcooldown` |
| `dungeonworld.nearest` | `/dungeonworld nearest` |
| `dungeonworld.repair` | `/dungeonworld repair` |
| `dungeonworld.reset` | `/dungeonworld reset` |
| `dungeonworld.config` | `/dungeonworld config` |
| `dungeonworld.bypass` | Building and breaking in the dungeon, using blocked commands, and visiting in creative or spectator mode without an expedition |

## Only for some ranks

With LuckPerms, new players stay out until they have a rank:

```text
/lp group default permission set dungeonworld.enter false
/lp group member permission set dungeonworld.enter true
```

Give `dungeonworld.bypass` to builders only. Players who have it are not in adventure mode.
