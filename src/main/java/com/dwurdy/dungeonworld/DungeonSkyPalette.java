package com.dwurdy.dungeonworld;

import net.minecraft.world.phys.Vec3;

/** Client side: the sky colors come from the server, see {@link DungeonRules}. */
public final class DungeonSkyPalette {
    private DungeonSkyPalette() {
    }

    public static Vec3 color(double dayTime) {
        double daylight = Math.max(0.0, Math.min(1.0, Math.cos((dayTime - 6000.0) * Math.PI / 12000.0) * 2.0 + 0.5));
        DungeonRules rules = DungeonRules.client();
        return Vec3.fromRGB24(rules.nightColor()).lerp(Vec3.fromRGB24(rules.dayColor()), daylight);
    }
}
