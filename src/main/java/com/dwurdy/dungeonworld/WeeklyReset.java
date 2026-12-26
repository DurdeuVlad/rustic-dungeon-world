package com.dwurdy.dungeonworld;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.TickEvent;
import org.slf4j.Logger;

/**
 * Scheduled reset of the dungeon dimension, by default every week. The world files can only be swapped while no level is
 * loaded, so the reset itself always happens in {@link #beforeStart}. When it falls due on a running
 * server, the {@code whenDue} setting decides between waiting for the next restart and stopping the
 * server right away (for hosts that start it again by themselves).
 */
public final class WeeklyReset {
    /** What to do when the reset time passes while the server is running. */
    public enum WhenDue {
        NEXT_RESTART, STOP_SERVER
    }

    /** Outcome of {@code /dungeonworld reset now}. */
    public enum Request {
        FAILED, NEXT_START, STOPPING
    }

    private static final Logger LOG = LogUtils.getLogger();
    private static final String SYSTEM_ZONE = "system";
    private static final Pattern ARCHIVE = Pattern.compile("(\\d+)-[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    static final ForgeConfigSpec SPEC;
    static final ForgeConfigSpec.BooleanValue ENABLED;
    static final ForgeConfigSpec.EnumValue<WhenDue> WHEN_DUE;
    static final ForgeConfigSpec.ConfigValue<String> ZONE;
    static final ForgeConfigSpec.EnumValue<DayOfWeek> DAY;
    static final ForgeConfigSpec.IntValue HOUR;
    static final ForgeConfigSpec.IntValue EVERY_DAYS;
    static final ForgeConfigSpec.ConfigValue<List<? extends Integer>> WARNING_MINUTES;
    static final ForgeConfigSpec.IntValue KEEP_BACKUPS;
    private static long completedAt;
    private static long generation;
    private static boolean stopping;
    private static boolean announcedDue;
    /** Warnings already given for the next reset, in minutes. */
    private static final Set<Integer> WARNED = new HashSet<>();
    /** The settings the schedule was last read with. */
    private static List<Object> schedule;

    private WeeklyReset() {
    }

    public static long generation() {
        return generation;
    }

    /** True while the server is on its way down for a reset; portals don't let anyone in then. */
    public static boolean pending() {
        return stopping;
    }

    /** One line on the schedule for {@code /dungeonworld reset}. */
    public static Component describe(MinecraftServer server) {
        followSchedule(server);
        ZoneId zone = zone();
        Instant now = Instant.now();
        if (completedAt == 0L && Files.exists(stateFile(server)) || scheduled(server) && due(now, zone) > completedAt) {
            return Texts.of("reset.waiting");
        }
        if (!scheduled(server)) {
            return Texts.of("reset.off");
        }
        String next = next(now, zone).atZone(zone).format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + " " + zone.getId();
        return Texts.of("reset.next", next, generation);
    }

    /** Operator-triggered reset. Works with the weekly schedule turned off, and in single player. */
    public static Request requestNow(MinecraftServer server) {
        if (stopping) {
            return Request.FAILED;
        }
        boolean stop = server.isDedicatedServer() && WHEN_DUE.get() == WhenDue.STOP_SERVER;
        if (stop && !returnPlayers(server)) {
            return Request.FAILED;
        }
        try {
            // completedAt = 0 marks the reset as due whatever the schedule says.
            save(stateFile(server), 0L, generation);
            completedAt = 0L;
            if (stop) {
                stopServer(server, "manual-dungeon-reset");
            }
        } catch (IOException e) {
            LOG.error("Manual dungeon reset failed: cannot write the reset files", e);
            return Request.FAILED;
        }
        return stop ? Request.STOPPING : Request.NEXT_START;
    }

    /**
     * The last reset time that is not after {@code now}. Resets fall on every {@code everyDays}-th day,
     * counted from one fixed {@code day} long ago, so 7 is that day every week and 14 every second one.
     */
    static Instant latest(Instant now, ZoneId zone, DayOfWeek day, int hour, int everyDays) {
        LocalDate first = LocalDate.EPOCH.with(TemporalAdjusters.nextOrSame(day));
        LocalDate today = now.atZone(zone).toLocalDate();
        LocalDate date = today.minusDays(Math.floorMod(ChronoUnit.DAYS.between(first, today), (long) everyDays));
        Instant candidate = date.atTime(hour, 0).atZone(zone).toInstant();
        return candidate.isAfter(now) ? date.minusDays(everyDays).atTime(hour, 0).atZone(zone).toInstant() : candidate;
    }

    static Instant next(Instant now, ZoneId zone, DayOfWeek day, int hour, int everyDays) {
        return latest(now, zone, day, hour, everyDays).atZone(zone).toLocalDate().plusDays(everyDays).atTime(hour, 0).atZone(zone).toInstant();
    }

    private static Instant next(Instant now, ZoneId zone) {
        return next(now, zone, DAY.get(), HOUR.get(), EVERY_DAYS.get());
    }

    private static long due(Instant now, ZoneId zone) {
        return latest(now, zone, DAY.get(), HOUR.get(), EVERY_DAYS.get()).toEpochMilli();
    }

    private static List<Object> schedule() {
        return List.of(ENABLED.get(), ZONE.get(), DAY.get(), HOUR.get(), EVERY_DAYS.get());
    }

    /**
     * A new schedule on a running server counts from now on. Otherwise its last reset time, which nobody
     * knew about, would count as missed and could stop the server on the spot.
     */
    private static void followSchedule(MinecraftServer server) {
        List<Object> now = schedule();
        if (now.equals(schedule) || !server.isDedicatedServer()) {
            return;
        }
        schedule = now;
        WARNED.clear();
        long due = due(Instant.now(), zone());
        if (completedAt == 0L || announcedDue || completedAt >= due) {
            return;
        }
        completedAt = due;
        try {
            save(stateFile(server), completedAt, generation);
        } catch (IOException e) {
            LOG.error("Could not save the new dungeon reset schedule", e);
        }
    }

    static ZoneId zone() {
        String id = ZONE.get();
        return id.equalsIgnoreCase(SYSTEM_ZONE) ? ZoneId.systemDefault() : ZoneId.of(id);
    }

    private static boolean scheduled(MinecraftServer server) {
        return ENABLED.get() && server.isDedicatedServer();
    }

    private static Path root(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
    }

    private static Path stateFile(MinecraftServer server) {
        return root(server).resolve("data/rustic-dungeon-reset.properties");
    }

    static void beforeStart(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        stopping = false;
        announcedDue = false;
        WARNED.clear();
        schedule = schedule();
        generation = 0L;
        long due = due(Instant.now(), zone());
        completedAt = due;
        Path file = stateFile(server);
        boolean known = Files.exists(file);
        if (!known && !scheduled(server)) {
            return;
        }
        // A problem here must never keep the world from starting: skip the reset and try again next time.
        try {
            if (known) {
                Properties state = load(file);
                generation = number(state, "generation", 0L);
                completedAt = number(state, "completedAt", due);
                if (completedAt == 0L || scheduled(server) && completedAt < due) {
                    Path archive = archiveDimension(root(server), System.currentTimeMillis());
                    completedAt = due;
                    ++generation;
                    LOG.info("Dungeon reset completed; generation {}, old dimension kept in {}", generation, archive);
                    pruneArchives(root(server), KEEP_BACKUPS.get());
                }
            }
            save(file, completedAt, generation);
        } catch (IOException e) {
            LOG.error("Dungeon reset skipped, the dungeon world stays as it is. Will try again on the next start", e);
        }
    }

    private static Properties load(Path file) throws IOException {
        Properties state = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            state.load(in);
        } catch (IllegalArgumentException e) {
            LOG.warn("Dungeon reset state in {} is damaged, starting a new schedule", file);
        }
        return state;
    }

    static long number(Properties state, String key, long fallback) {
        try {
            return Long.parseLong(state.getProperty(key, "").trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void save(Path file, long completed, long resets) throws IOException {
        Properties state = new Properties();
        state.setProperty("completedAt", Long.toString(completed));
        state.setProperty("generation", Long.toString(resets));
        Files.createDirectories(file.getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        try (OutputStream out = Files.newOutputStream(temp)) {
            state.store(out, "Dungeon reset schedule, real UTC epoch milliseconds");
        }
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    static Path archiveDimension(Path worldRoot, long stamp) throws IOException {
        Path root = worldRoot.toAbsolutePath().normalize();
        Path target = root.resolve("dimensions/dungeonworld/dungeon").normalize();
        if (!target.startsWith(root.resolve("dimensions"))) {
            throw new IOException("Dimension path escaped the world");
        }
        if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
            return null;
        }
        if (Files.isSymbolicLink(target) || !target.toRealPath().startsWith(root.toRealPath().resolve("dimensions"))) {
            throw new IOException("Refusing to reset a dimension outside the world or through a symlink");
        }
        Path backups = root.resolve("dungeon-world-backups");
        Files.createDirectories(backups);
        if (!backups.toRealPath().startsWith(root.toRealPath())) {
            throw new IOException("Backup path escaped the world");
        }
        Path destination = backups.resolve(stamp + "-" + UUID.randomUUID());
        Files.move(target, destination);
        return destination;
    }

    /** Deletes the oldest archived dimensions, only touching folders named the way {@link #archiveDimension} names them. */
    static void pruneArchives(Path worldRoot, int keep) {
        Path backups = worldRoot.resolve("dungeon-world-backups");
        if (keep < 0 || !Files.isDirectory(backups, LinkOption.NOFOLLOW_LINKS)) {
            return;
        }
        try (Stream<Path> entries = Files.list(backups)) {
            List<Path> old = entries
                .filter(path -> ARCHIVE.matcher(path.getFileName().toString()).matches() && Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS))
                .sorted(Comparator.comparingLong(WeeklyReset::stamp).reversed())
                .skip(keep)
                .toList();
            for (Path path : old) {
                deleteTree(path);
                LOG.info("Deleted old dungeon backup {}", path);
            }
        } catch (IOException e) {
            LOG.warn("Could not delete old dungeon backups in {}", backups, e);
        }
    }

    private static long stamp(Path archive) {
        String name = archive.getFileName().toString();
        return Long.parseLong(name.substring(0, name.indexOf('-')));
    }

    private static void deleteTree(Path root) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException error) throws IOException {
                if (error != null) {
                    throw error;
                }
                Files.delete(directory);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    static void tick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = event.getServer();
        if (event.phase != TickEvent.Phase.END || stopping || server.getTickCount() % 20 != 0) {
            return;
        }
        followSchedule(server);
        if (!scheduled(server)) {
            return;
        }
        Instant now = Instant.now();
        ZoneId zone = zone();
        boolean stop = WHEN_DUE.get() == WhenDue.STOP_SERVER;
        if (due(now, zone) > completedAt) {
            if (!stop) {
                if (!announcedDue) {
                    announcedDue = true;
                    LOG.info("Dungeon reset is due and will run on the next server start");
                    broadcast(server, "due");
                }
                return;
            }
            if (returnPlayers(server)) {
                try {
                    stopServer(server, "weekly-dungeon-reset");
                } catch (IOException e) {
                    LOG.error("Weekly reset delayed: cannot write restart request", e);
                }
            }
            return;
        }
        if (!stop) {
            return;
        }
        long seconds = Duration.between(now, next(now, zone)).getSeconds();
        WARNED.removeIf(minutes -> seconds > minutes * 60L);
        boolean warn = false;
        for (Integer minutes : WARNING_MINUTES.get()) {
            warn |= seconds <= minutes * 60L && WARNED.add(minutes);
        }
        if (warn) {
            // The time that is really left: a server that starts shortly before the reset is late for the first warnings.
            long left = Math.max(1L, (seconds + 59L) / 60L);
            if (left == 1L) {
                broadcast(server, "warn1");
            } else {
                broadcast(server, "warning", left);
            }
        }
    }

    /** Ends every running expedition. False if someone could not be moved out. */
    private static boolean returnPlayers(MinecraftServer server) {
        long now = System.currentTimeMillis();
        for (ServerPlayer p : List.copyOf(server.getPlayerList().getPlayers())) {
            long endsAt = DungeonWorld.data(p).getLong("endsAt");
            if (endsAt > 0L || DungeonWorld.dungeon(p.level())) {
                DungeonWorld.finish(p, Texts.of("run.reset"), endsAt > 0L ? Math.min(now, endsAt) : now, Ending.DUNGEON_RESET);
            }
            if (DungeonWorld.dungeon(p.level())) {
                LOG.error("Dungeon reset delayed: failed to return player {}", p.getGameProfile().getName());
                return false;
            }
        }
        return true;
    }

    private static void stopServer(MinecraftServer server, String reason) throws IOException {
        Files.writeString(server.getServerDirectory().toPath().resolve(".dungeon-world-restart-request"), reason + "\n");
        stopping = true;
        broadcast(server, "stopping");
        server.halt(false);
    }

    private static void broadcast(MinecraftServer server, String key, Object... args) {
        server.getPlayerList().broadcastSystemMessage(Texts.of("reset." + key, args), false);
    }

    private static boolean validZone(Object value) {
        if (!(value instanceof String id)) {
            return false;
        }
        try {
            return id.equalsIgnoreCase(SYSTEM_ZONE) || ZoneId.of(id) != null;
        } catch (Exception e) {
            return false;
        }
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        ENABLED = b.comment("Reset the dungeon dimension on a schedule. Dedicated servers only; in single player use /dungeonworld reset now.").define("enabled", true);
        WHEN_DUE = b.comment("What happens when the reset time passes while the server is running.",
                "NEXT_RESTART: the dungeon resets the next time the server starts. Nothing is stopped.",
                "STOP_SERVER: warn players, return them and stop the server right away. Only use this if your host or a script starts the server again by itself.").defineEnum("whenDue", WhenDue.NEXT_RESTART);
        ZONE = b.comment("Time zone of the schedule: \"system\" for the time zone of the server, or a name such as \"Europe/Bucharest\".").define("timezone", SYSTEM_ZONE, WeeklyReset::validZone);
        EVERY_DAYS = b.comment("Days from one reset to the next: 7 is every week, 14 every second week, 1 every day.",
                "With 7, 14, 21 and so on every reset falls on \"day\". With other numbers the days are counted from a fixed \"day\" in the past; /dungeonworld reset shows the next one.").defineInRange("everyDays", 7, 1, 365);
        WARNING_MINUTES = b.comment("Minutes before the reset at which players are warned. Only with STOP_SERVER. Empty means no warning.")
            .defineListAllowEmpty("warningMinutes", List.of(5, 1), value -> value instanceof Integer minutes && minutes >= 1 && minutes <= 1440);
        DAY = b.comment("Day of the week the resets are counted from.").defineEnum("day", DayOfWeek.MONDAY);
        HOUR = b.comment("Hour of the day, 0 to 23.").defineInRange("hour", 5, 0, 23);
        KEEP_BACKUPS = b.comment("Old dungeon dimensions kept in <world>/dungeon-world-backups after a reset. Older ones are deleted. -1 keeps all of them.").defineInRange("keepBackups", 2, -1, 1000);
        SPEC = b.build();
    }
}
