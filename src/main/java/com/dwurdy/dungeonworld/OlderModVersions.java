package com.dwurdy.dungeonworld;

import java.nio.file.Files;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforgespi.language.IModFileInfo;

/**
 * Keeps worlds loading beside older versions of the structure mods. A structure that points at
 * content its mod does not have yet stops every world from loading, so those structures are switched
 * off by a small built-in datapack (see {@code compat/} in the mod's resources).
 */
final class OlderModVersions {
    private OlderModVersions() {
    }

    static void addPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        if (lacks("dungeons_arise", "data/dungeons_arise/worldgen/template_pool/mining_complex/mining_complex_start.json")) {
            add(event, "no_mining_complex");
        }
        if (lacks("block_factorys_bosses", "data/block_factorys_bosses/structure/kraken_ship_seed.nbt")) {
            add(event, "no_kraken_ship");
        }
    }

    private static boolean lacks(String mod, String... path) {
        IModFileInfo info = ModList.get().getModFileById(mod);
        return info != null && !Files.exists(info.getFile().findResource(path));
    }

    private static void add(AddPackFindersEvent event, String name) {
        event.addPackFinders(DungeonWorld.id("compat/" + name), PackType.SERVER_DATA,
            Component.literal("Dungeon World: " + name.replace('_', ' ')), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
