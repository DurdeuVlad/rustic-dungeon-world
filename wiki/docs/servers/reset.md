---
title: Schedule the reset
description: Choose the day and hour, and what happens when the time comes.
keywords: [reset, weekly, daily, schedule, restart, time zone, backup, regenerate, stop server, wipe now]
---

Normally the dungeon resets every Monday at 05:00, in the time zone of the server. It does **not** stop your server: the reset happens at the next restart after that time.

## Which one fits you?

| Your server | What to set |
|---|---|
| Restarts every night anyway | Nothing. It resets in the first restart after Monday 05:00 |
| Runs for weeks, and the host starts it again after a stop | `reset.whenDue` to `STOP_SERVER` |
| Runs for weeks, and nobody starts it again | Leave it, and restart by hand |

With `STOP_SERVER` players are warned 5 minutes and 1 minute before, brought to their portals, and the server stops:

```text
/dungeonworld config set reset.whenDue STOP_SERVER
```

!!! warning
    Use it only if something starts the server again by itself. Otherwise it stays off.

## Another day or hour

Friday at 18:00 in Berlin:

```text
/dungeonworld config set reset.day FRIDAY
/dungeonworld config set reset.hour 18
/dungeonworld config set reset.timezone Europe/Berlin
```

Every day:

```text
/dungeonworld config set reset.everyDays 1
```

`/dungeonworld reset` shows when the next one is.

## Reset now

```text
/dungeonworld reset now
```

It happens the next time the server starts. With `STOP_SERVER` the server stops right away.

## The old dungeons

The last two are kept in the folder of your world, under `dungeon-world-backups`. Older ones are deleted. They can be large: set `reset.keepBackups` to 0 if you have little space, or to -1 to keep all.
