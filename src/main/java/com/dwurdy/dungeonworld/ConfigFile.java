package com.dwurdy.dungeonworld;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.IConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * Changes a setting while the server runs. Forge writes the file in place on every change and reads it again when it
 * changes. On a busy server it can read a half written file, take it for a broken one and put every setting back to
 * its default. Here the new file appears in one step.
 */
final class ConfigFile {
    private static final Map<IConfigSpec<?>, ModConfig> LOADED = new ConcurrentHashMap<>();

    private ConfigFile() {
    }

    static void loaded(ModConfigEvent.Loading event) {
        LOADED.put(event.getConfig().getSpec(), event.getConfig());
    }

    static <T> void set(ForgeConfigSpec spec, ForgeConfigSpec.ConfigValue<T> setting, T value) {
        ModConfig file = LOADED.get(spec);
        List<String> path = setting.getPath();
        Config section = file.getConfigData();
        if (path.size() > 1) {
            section = section.get(path.subList(0, path.size() - 1));
        }
        // Setting the entry itself, because set() on the top level writes the file in place.
        String name = path.get(path.size() - 1);
        section.entrySet().stream().filter(entry -> entry.getKey().equals(name)).findFirst().orElseThrow().setValue(value);
        setting.clearCache();
        write(file);
    }

    private static void write(ModConfig file) {
        Path target = file.getFullPath();
        Path next = target.resolveSibling(target.getFileName() + ".new");
        try {
            Files.writeString(next, TomlFormat.instance().createWriter().writeToString(file.getConfigData()));
            Files.move(next, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
