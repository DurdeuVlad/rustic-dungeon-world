package com.dwurdy.dungeonworld;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/** Limits for monsters that In Control rules spawn with the entity tag {@link #TAG}. */
public final class DungeonSpawnLimits {
    public static final String TAG = "rustic_dungeon_free_spawn";

    private DungeonSpawnLimits() {
    }

    static void finalizeSpawn(FinalizeSpawnEvent event) {
        Mob mob = event.getEntity();
        if (!mob.getTags().contains(TAG) || !(mob.level() instanceof ServerLevel level) || !DungeonWorld.dungeon(level)) {
            return;
        }
        int everywhere = limit(DungeonSettings.TAGGED_MOB_LIMIT.get());
        int nearby = limit(DungeonSettings.NEARBY_TAGGED_MOB_LIMIT.get());
        double reach = DungeonSettings.NEARBY_BLOCKS.get();
        for (Entity existing : level.getAllEntities()) {
            if (everywhere <= 0 || nearby <= 0) {
                break;
            }
            if (existing.isAlive() && existing.getTags().contains(TAG)) {
                --everywhere;
                if (existing.distanceToSqr(mob) <= reach * reach) {
                    --nearby;
                }
            }
        }
        if (everywhere <= 0 || nearby <= 0) {
            event.setSpawnCancelled(true);
        }
    }

    private static int limit(int setting) {
        return setting < 0 ? Integer.MAX_VALUE : setting;
    }
}
