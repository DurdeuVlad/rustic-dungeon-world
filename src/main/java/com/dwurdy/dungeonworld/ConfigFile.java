package com.dwurdy.dungeonworld;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.file.FileNotFoundAction;
import com.electronwill.nightconfig.core.file.FileWatcher;
import com.electronwill.nightconfig.toml.TomlFormat;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.config.ConfigFileTypeHandler;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import org.slf4j.Logger;

/**
 * Changes and rereads one of the server's settings files while the server runs, in place of Forge 1.20.1's own watcher.
 * That one misses edits, and on a busy server it can read a half written file, take it for a broken one and put
 * every setting back to its default. Here a change by command appears in one step, and edits by hand are looked
 * for once a second on the server thread.
 */
final class ConfigFile {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<ForgeConfigSpec, ConfigFile> LOADED = new ConcurrentHashMap<>();

    private final ForgeConfigSpec spec;
    private final CommentedFileConfig file;
    private boolean watched;
    private long seen;
    private long pending;

    private ConfigFile(ForgeConfigSpec spec, CommentedFileConfig file) {
        this.spec = spec;
        this.file = file;
    }

    /** The client's own file stays with Forge. */
    static void loaded(ModConfigEvent.Loading event) {
        ModConfig config = event.getConfig();
        if (config.getType() == ModConfig.Type.COMMON && config.getSpec() instanceof ForgeConfigSpec spec && config.getConfigData() instanceof CommentedFileConfig file) {
            LOADED.put(spec, new ConfigFile(spec, file));
        }
    }

    static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 20 == 0) {
            LOADED.values().forEach(ConfigFile::check);
        }
    }

    static <T> void set(ForgeConfigSpec spec, ForgeConfigSpec.ConfigValue<T> setting, T value) {
        LOADED.get(spec).set(setting, value);
    }

    private <T> void set(ForgeConfigSpec.ConfigValue<T> setting, T value) {
        takeOver();
        if (time() != seen) {
            // An edit by hand from this very second would be lost otherwise.
            reload();
        }
        List<String> path = setting.getPath();
        Config section = path.size() > 1 ? file.get(path.subList(0, path.size() - 1)) : file;
        // Setting the entry itself, because set() on the top level writes the file in place.
        String name = path.get(path.size() - 1);
        section.entrySet().stream().filter(entry -> entry.getKey().equals(name)).findFirst().orElseThrow().setValue(value);
        setting.clearCache();
        write();
    }

    private void write() {
        Path target = file.getNioPath();
        Path next = target.resolveSibling(target.getFileName() + ".new");
        try {
            Files.writeString(next, TomlFormat.instance().createWriter().writeToString(file));
            Files.move(next, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        seen = pending = time();
    }

    private void check() {
        takeOver();
        long time = time();
        // Unchanged for a second: whoever wrote it is done.
        if (time != seen && time == pending) {
            reload();
        }
        pending = time;
    }

    private void takeOver() {
        if (watched) {
            return;
        }
        watched = true;
        seen = pending = time();
        try {
            // Replaces what Forge does when this file changes.
            FileWatcher.defaultInstance().setWatch(file.getNioPath(), () -> { });
        } catch (IOException e) {
            LOG.warn("Dungeon World: can't take over {} from Forge", file.getNioPath(), e);
        }
    }

    /** When the file was last written; 0 while there is none. */
    private long time() {
        return file.getFile().lastModified();
    }

    private void reload() {
        long time = time();
        if (time == 0L) {
            return;
        }
        seen = time;
        try {
            CommentedConfig edited = TomlFormat.instance().createParser().parse(file.getNioPath(), FileNotFoundAction.THROW_ERROR);
            if (edited.isEmpty()) {
                // Emptied by an editor that isn't done yet.
                return;
            }
            if (!spec.isCorrect(edited)) {
                ConfigFileTypeHandler.backUpConfig(file);
            }
            file.load();
            // Puts bad values back to their default and clears what is cached.
            spec.setConfig(file);
        } catch (RuntimeException e) {
            LOG.warn("Dungeon World: {} can't be read, the settings stay as they were: {}", file.getNioPath(), e.getMessage());
            return;
        }
        seen = pending = time();
    }
}
