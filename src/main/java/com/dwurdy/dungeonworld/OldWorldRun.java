package com.dwurdy.dungeonworld;

import net.minecraft.nbt.CompoundTag;

/**
 * Forge on Minecraft 1.20.1 saved the expedition under "ForgeData", which NeoForge neither reads nor keeps.
 * Without it a player who logged off in the dungeon comes back in adventure mode, away from their portal.
 */
final class OldWorldRun {
    private OldWorldRun() {
    }

    /** Copies {@code key} from a player file of the old version, unless the player already has that data here. */
    static void adopt(CompoundTag current, CompoundTag saved, String key) {
        CompoundTag old = saved.getCompound("ForgeData").getCompound(key);
        if (!old.isEmpty() && !current.contains(key)) {
            current.put(key, old.copy());
        }
    }
}
