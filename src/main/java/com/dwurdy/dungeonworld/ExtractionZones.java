package com.dwurdy.dungeonworld;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;

/** Counts down while a player on an expedition stands on an extraction pad. */
public final class ExtractionZones {
    static final Map<UUID, Progress> WAITING = new HashMap<>();

    private ExtractionZones() {
    }

    static BlockPos zone(ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        int radius = DungeonSettings.EXTRACTION_RADIUS.get();
        for (int dx = -radius; dx <= radius; ++dx) {
            for (int dz = -radius; dz <= radius; ++dz) {
                BlockPos pos = feet.offset(dx, -1, dz);
                if (player.level().getBlockState(pos).is(DungeonWorld.EXTRACTION.get())) {
                    return pos;
                }
            }
        }
        return null;
    }

    static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            update(player, player.level().getGameTime());
        }
    }

    /** {@code now} is game time, so a paused single-player world does not count. */
    static void update(ServerPlayer player, long now) {
        UUID id = player.getUUID();
        boolean running = player.isAlive() && DungeonWorld.dungeon(player.level()) && DungeonWorld.data(player).getLong("endsAt") > System.currentTimeMillis();
        BlockPos marker = running ? zone(player) : null;
        int needed = DungeonSettings.EXTRACTION_SECONDS.get();
        if (marker == null) {
            if (WAITING.remove(id) != null && running) {
                player.displayClientMessage(Texts.of("extract.interrupted", needed), true);
            }
            return;
        }
        Progress progress = WAITING.get(id);
        if (progress == null || !progress.marker().equals(marker) && progress.marker().distManhattan(marker) > 16) {
            progress = new Progress(marker, now);
            WAITING.put(id, progress);
        }
        long remaining = Math.max(0L, needed - (now - progress.started()) / 20L);
        if (remaining == 0L) {
            WAITING.remove(id);
            int percent = DungeonSettings.EXTRACTION_COOLDOWN_PERCENT.get();
            long wait = DungeonSettings.COOLDOWN_SECONDS.get() * (long) percent / 100L;
            Component text = wait > 0L
                ? Texts.of("extract.done", DungeonWorld.clock(wait))
                : Texts.of("extract.done_ready");
            DungeonWorld.finish(player, text, System.currentTimeMillis(), Ending.EXTRACTED);
        } else if (player.tickCount % 20 == 0) {
            player.displayClientMessage(Texts.of("extract.progress", remaining), true);
        }
    }

    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        WAITING.remove(event.getEntity().getUUID());
    }

    record Progress(BlockPos marker, long started) {
    }
}
