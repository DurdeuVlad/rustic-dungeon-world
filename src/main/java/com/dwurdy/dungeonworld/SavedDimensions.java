package com.dwurdy.dungeonworld;

import net.minecraft.nbt.CompoundTag;

/**
 * Minecraft 1.20.1 writes every dimension into level.dat, and then refuses to open the world when the mod of
 * one of them is gone. Dungeon World needs no such entry: the game adds the dimension from the mod's own data
 * whenever a world is opened. So it is left out, and the world still opens without Dungeon World.
 */
public final class SavedDimensions {
    private SavedDimensions() {
    }

    /** @param levelData what is about to be written into level.dat */
    public static void leaveOutDungeon(CompoundTag levelData) {
        levelData.getCompound("WorldGenSettings").getCompound("dimensions").remove(DungeonWorld.ID + ":dungeon");
    }
}
