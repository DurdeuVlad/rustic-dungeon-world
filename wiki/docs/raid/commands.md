---
title: Player commands
description: The two commands every player can use.
keywords: [command, leave, status, time left]
---

| Command | What it does |
|---|---|
| `/dungeonworld` | Shows your time left, or the wait until your next expedition |
| `/dungeonworld leave` | Ends your expedition and takes you to your portal, with your things and the full wait |

## Move or hide the timer

Each player has a file for this on their own computer: `config/dungeonworld-client.toml`.

| Setting | Default | What it does |
|---|---|---|
| `hudAnchor` | `BOTTOM` | `BOTTOM`, `TOP` or `HIDDEN` |
| `hudOffset` | 82 | Distance from that edge. Raise it if another mod draws in the same place |
| `hudPointer` | true | Shows the way to the extraction zone |
| `hudTimeColor` | `#FFD480` | Colour of the timer |
| `hudWarningSeconds` | 300 | The timer turns red when this many seconds are left |
| `hudWarningColor` | `#FF6666` | That red |
| `hudPointerColor` | `#8CFF8C` | Colour of the way to the zone |

Commands for admins are on [Staff commands](../servers/commands.md).
