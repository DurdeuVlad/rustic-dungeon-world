package com.dwurdy.dungeonworld;

import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.event.AddPackFindersEvent;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.forgespi.language.IModFileInfo;

/**
 * Keeps worlds loading beside older versions of the structure mods. A structure that points at
 * content its mod does not have yet stops every world from loading, so small built-in datapacks switch
 * those structures off or replace them with the older form (see {@code compat/} in the mod's resources).
 *
 * <p>The same goes for a missing optional mod on Forge before 47.2.5: it reads a file before it checks the
 * file's {@code forge:conditions}, and what was read stops the world from loading. The {@code without_*} packs
 * hide those files from the start.
 */
final class OlderModVersions {
    private OlderModVersions() {
    }

    static void addPacks(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) {
            return;
        }
        if (!ModList.get().isLoaded("born_in_chaos_v1")) {
            add(event, "without_born_in_chaos");
        }
        if (!ModList.get().isLoaded("block_factorys_bosses")) {
            add(event, "without_bosses_rise");
        }
        if (lacks("dungeons_arise", "data/dungeons_arise/worldgen/template_pool/keep_kayra/keep_kayra_start.json")) {
            add(event, "old_keep_kayra");
        }
        if (lacks("block_factorys_bosses", "data/block_factorys_bosses/worldgen/template_pool/kraken_ship_seed.json")) {
            add(event, "no_kraken_ship");
        }
        if (lacks("block_factorys_bosses", "net/unusual/block_factorys_bosses/structures/UnderworldArenaStructure.class")) {
            add(event, "old_underworld_arena");
        }
    }

    private static boolean lacks(String mod, String... path) {
        IModFileInfo info = ModList.get().getModFileById(mod);
        return info != null && !Files.exists(info.getFile().findResource(path));
    }

    private static void add(AddPackFindersEvent event, String name) {
        Path folder = ModList.get().getModFileById(DungeonWorld.ID).getFile().findResource("compat", name);
        Pack pack = Pack.readMetaAndCreate("dungeonworld:compat/" + name, Component.literal("Dungeon World: " + name.replace('_', ' ')), true,
            id -> new PathPackResources(id, true, folder), PackType.SERVER_DATA, Pack.Position.TOP, PackSource.BUILT_IN);
        event.addRepositorySource(packs -> packs.accept(pack));
    }
}
