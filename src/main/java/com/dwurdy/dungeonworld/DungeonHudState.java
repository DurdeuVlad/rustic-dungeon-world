package com.dwurdy.dungeonworld;

import java.util.Optional;
import net.minecraft.core.BlockPos;

/** Last expedition state the server sent to this client. */
final class DungeonHudState {
    static long seconds;
    static long receivedAt;
    static BlockPos zone;

    private DungeonHudState() {
    }

    static void update(long remaining, Optional<BlockPos> extraction) {
        seconds = remaining;
        zone = extraction.orElse(null);
        receivedAt = System.nanoTime();
    }

    static void clear() {
        update(0L, Optional.empty());
    }

    /** Clockwise angle in degrees from where the player looks ({@code yaw}) to an offset of dx/dz blocks. */
    static float turn(double dx, double dz, float yaw) {
        float turn = (float) (Math.toDegrees(Math.atan2(-dx, dz)) - yaw) % 360.0f;
        return turn < 0.0f ? turn + 360.0f : turn;
    }
}
