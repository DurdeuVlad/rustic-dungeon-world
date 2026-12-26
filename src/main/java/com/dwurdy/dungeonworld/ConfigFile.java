package com.dwurdy.dungeonworld;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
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
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ConfigFileTypeHandler;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.loading.FMLConfig;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

/**
 * Completes, changes and rereads one of the mod's settings files, in place of Forge 1.20.1.
 * Forge's own watcher misses edits, and on a busy computer it can read a half written file, take it for a broken one
 * and put every setting back to its default. Here a file is complete before Forge first reads it, a change appears in
 * one step, and edits by hand are looked for once a second on the game's own thread.
 */
final class ConfigFile {
    private static final Logger LOG = LogUtils.getLogger();
    private static final Map<ForgeConfigSpec, ConfigFile> LOADED = new ConcurrentHashMap<>();

    private final ForgeConfigSpec spec;
    private final CommentedFileConfig file;
    private final ModConfig.Type type;
    /** 0 before the first check, so that an edit made while the game was starting is found too. */
    private long seen;
    private long pending;

    private ConfigFile(ForgeConfigSpec spec, CommentedFileConfig file, ModConfig.Type type) {
        this.spec = spec;
        this.file = file;
        this.type = type;
    }

    static void register(ModLoadingContext container, ModConfig.Type type, ForgeConfigSpec spec, String name) {
        try {
            complete(spec, FMLPaths.CONFIGDIR.get().resolve(name), FMLPaths.GAMEDIR.get().resolve(FMLConfig.defaultConfigPath()).resolve(name));
        } catch (IOException | RuntimeException e) {
            LOG.warn("Dungeon World: can't prepare {}, Forge will load it as it is: {}", name, e.getMessage());
        }
        container.registerConfig(type, spec, name);
    }

    /**
     * Adds what an older file lacks. Forge would do that in many small steps while its watcher may already be reading
     * the file. A missing file starts as a copy of the modpack's default, as it does in Forge.
     */
    static void complete(ForgeConfigSpec spec, Path target, Path packDefault) throws IOException {
        Path source = Files.exists(target) ? target : packDefault;
        if (!Files.exists(source)) {
            return;
        }
        CommentedConfig settings = TomlFormat.instance().createParser().parse(source, FileNotFoundAction.THROW_ERROR);
        boolean correct = spec.isCorrect(settings);
        if (!correct) {
            spec.correct(settings);
        }
        if (!correct || source != target) {
            Files.createDirectories(target.getParent());
            replace(target, settings);
        }
    }

    static void loaded(ModConfigEvent.Loading event) {
        ModConfig config = event.getConfig();
        if (config.getSpec() instanceof ForgeConfigSpec spec && config.getConfigData() instanceof CommentedFileConfig file) {
            LOADED.put(spec, new ConfigFile(spec, file, config.getType()));
            try {
                // Replaces what Forge does when this file changes.
                FileWatcher.defaultInstance().setWatch(file.getNioPath(), () -> { });
            } catch (IOException e) {
                LOG.warn("Dungeon World: can't take over {} from Forge", file.getNioPath(), e);
            }
        }
    }

    static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 20 == 0) {
            check(ModConfig.Type.COMMON);
        }
    }

    /** Call this once a second on the thread that uses the files of this type. */
    static void check(ModConfig.Type type) {
        LOADED.values().stream().filter(loaded -> loaded.type == type).forEach(ConfigFile::check);
    }

    static <T> void set(ForgeConfigSpec spec, ForgeConfigSpec.ConfigValue<T> setting, T value) {
        LOADED.get(spec).set(setting, value);
    }

    private <T> void set(ForgeConfigSpec.ConfigValue<T> setting, T value) {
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
        try {
            replace(file.getNioPath(), file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        seen = pending = time();
    }

    /** In one step, so that nobody ever reads half a file. */
    private static void replace(Path target, UnmodifiableConfig settings) throws IOException {
        Path next = target.resolveSibling(target.getFileName() + ".new");
        Files.writeString(next, TomlFormat.instance().createWriter().writeToString(settings));
        Files.move(next, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private void check() {
        long time = time();
        // Unchanged for a second: whoever wrote it is done.
        if (time != seen && time == pending) {
            reload();
        }
        pending = time;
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
