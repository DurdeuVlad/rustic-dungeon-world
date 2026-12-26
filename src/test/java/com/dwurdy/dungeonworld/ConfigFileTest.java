package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlFormat;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigFileTest {
    private static final String OLD = "runSeconds = 1800\n[biomes]\n\textraBiomeChance = 80\n";

    @TempDir
    Path game;

    private CommentedConfig complete() throws IOException {
        ConfigFile.complete(DungeonSettings.SPEC, file(), packDefault());
        CommentedConfig settings = TomlFormat.instance().createParser().parse(Files.readString(file()));
        assertTrue(DungeonSettings.SPEC.isCorrect(settings), "Forge has nothing left to correct");
        try (var files = Files.list(file().getParent())) {
            assertEquals(List.of(file()), files.toList());
        }
        return settings;
    }

    private Path file() {
        return game.resolve("config/dungeonworld-common.toml");
    }

    private Path packDefault() {
        return game.resolve("defaultconfigs/dungeonworld-common.toml");
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private static void assertKept(CommentedConfig settings) {
        assertEquals(1800, settings.getInt("runSeconds"));
        assertEquals(80, settings.getInt("biomes.extraBiomeChance"));
        assertEquals(14400, settings.getInt("cooldownSeconds"));
    }

    @Test
    void anOlderFileGetsTheNewSettingsAndKeepsItsOwn() throws IOException {
        write(file(), OLD);
        assertKept(complete());
    }

    @Test
    void aMissingFileStartsAsThePacksDefault() throws IOException {
        write(packDefault(), OLD);
        assertKept(complete());
        assertEquals(OLD, Files.readString(packDefault()));
    }

    @Test
    void aFileThatIsThereWinsOverThePacksDefault() throws IOException {
        write(packDefault(), "runSeconds = 600\n");
        write(file(), OLD);
        assertKept(complete());
    }

    @Test
    void aCompleteFileIsLeftAlone() throws IOException {
        write(file(), OLD);
        complete();
        String own = Files.readString(file()) + "\n\n";
        write(file(), own);
        ConfigFile.complete(DungeonSettings.SPEC, file(), packDefault());
        assertEquals(own, Files.readString(file()));
    }

    @Test
    void withoutAnyFileForgeWritesTheDefaults() throws IOException {
        ConfigFile.complete(DungeonSettings.SPEC, file(), packDefault());
        assertFalse(Files.exists(file()));
    }
}
