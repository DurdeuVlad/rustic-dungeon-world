package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WeeklyResetTest {
    private static final ZoneId ZONE = ZoneId.of("Europe/Bucharest");

    @Test
    void latestAndNextSurroundNow() {
        Instant now = Instant.parse("2026-12-21T02:59:00Z"); // Monday 04:59 local, one minute early
        assertEquals(Instant.parse("2026-12-14T03:00:00Z"), WeeklyReset.latest(now, ZONE, DayOfWeek.MONDAY, 5, 7));
        assertEquals(Instant.parse("2026-12-21T03:00:00Z"), WeeklyReset.next(now, ZONE, DayOfWeek.MONDAY, 5, 7));
    }

    @Test
    void scheduleKeepsLocalHourAcrossDaylightSaving() {
        Instant now = Instant.parse("2026-10-20T12:00:00Z");
        assertEquals(Instant.parse("2026-10-19T02:00:00Z"), WeeklyReset.latest(now, ZONE, DayOfWeek.MONDAY, 5, 7));
        assertEquals(Instant.parse("2026-10-26T03:00:00Z"), WeeklyReset.next(now, ZONE, DayOfWeek.MONDAY, 5, 7));
    }

    @Test
    void resetsEveryFewDays() {
        Instant monday = Instant.parse("2026-12-21T03:00:00Z");
        Instant now = Instant.parse("2026-12-26T12:00:00Z"); // Saturday
        assertEquals(Instant.parse("2026-12-26T03:00:00Z"), WeeklyReset.latest(now, ZONE, DayOfWeek.MONDAY, 5, 1));
        assertEquals(Instant.parse("2026-12-27T03:00:00Z"), WeeklyReset.next(now, ZONE, DayOfWeek.MONDAY, 5, 1));
        // Every second week is always the same weekday, and one of any two Mondays in a row.
        Instant latest = WeeklyReset.latest(now, ZONE, DayOfWeek.MONDAY, 5, 14);
        assertTrue(latest.equals(monday) || latest.equals(Instant.parse("2026-12-14T03:00:00Z")));
        for (int every = 1; every <= 40; ++every) {
            Instant next = WeeklyReset.next(now, ZONE, DayOfWeek.MONDAY, 5, every);
            assertTrue(next.isAfter(now));
            assertEquals(next, WeeklyReset.latest(next, ZONE, DayOfWeek.MONDAY, 5, every));
            assertEquals(WeeklyReset.latest(now, ZONE, DayOfWeek.MONDAY, 5, every), WeeklyReset.latest(next.minusSeconds(1), ZONE, DayOfWeek.MONDAY, 5, every));
        }
    }

    @Test
    void damagedStateFallsBackInsteadOfThrowing() {
        Properties state = new Properties();
        assertEquals(7L, WeeklyReset.number(state, "completedAt", 7L));
        state.setProperty("completedAt", "garbage");
        assertEquals(7L, WeeklyReset.number(state, "completedAt", 7L));
        state.setProperty("completedAt", "0");
        assertEquals(0L, WeeklyReset.number(state, "completedAt", 7L));
    }

    @Test
    void archivesOnlyTheDungeonAndPrunesOldest(@TempDir Path world) throws IOException {
        assertNull(WeeklyReset.archiveDimension(world, 1L));
        Path other = Files.createDirectories(world.resolve("dimensions/othermod/place"));
        Path backups = world.resolve("dungeon-world-backups");
        Path foreign = Files.createDirectories(backups.resolve("my-own-copy"));
        Path[] archives = new Path[4];
        for (int i = 0; i < archives.length; ++i) {
            Path region = Files.createDirectories(world.resolve("dimensions/dungeonworld/dungeon/region"));
            Files.writeString(region.resolve("r.0.0.mca"), "x");
            archives[i] = WeeklyReset.archiveDimension(world, 1000L + i);
        }
        WeeklyReset.pruneArchives(world, -1);
        assertTrue(Files.exists(archives[0]));
        WeeklyReset.pruneArchives(world, 2);
        assertFalse(Files.exists(archives[0]));
        assertFalse(Files.exists(archives[1]));
        assertTrue(Files.exists(archives[2].resolve("region/r.0.0.mca")));
        assertTrue(Files.exists(archives[3]));
        assertTrue(Files.exists(foreign));
        assertTrue(Files.exists(other));
    }
}
