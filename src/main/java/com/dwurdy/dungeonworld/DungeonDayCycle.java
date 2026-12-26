package com.dwurdy.dungeonworld;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.TickEvent;

/** The dungeon has its own day and night, by default a short day and a long night. */
public final class DungeonDayCycle {
    private static final long HALF = 12000L;

    private DungeonDayCycle() {
    }

    public static long skyTime(long gameTime) {
        return skyTime(gameTime, DungeonSettings.DAY_SECONDS.get() * 20L, DungeonSettings.NIGHT_SECONDS.get() * 20L);
    }

    static long skyTime(long gameTime, long day, long night) {
        long cycle = day + night;
        if (cycle == 0L) {
            return HALF / 2L;
        }
        long phase = Math.floorMod(gameTime, cycle);
        long sky = phase < day ? phase * HALF / day : HALF + (phase - day) * HALF / night;
        return Math.floorDiv(gameTime, cycle) * 2L * HALF + sky;
    }

    static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level && DungeonWorld.dungeon(level) && level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT)) {
            level.setDayTime(skyTime(level.getGameTime()));
        }
    }
}
