package com.dwurdy.dungeonworld;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * Shape of a dungeon portal: a 4x5 frame around a 2x3 portal, with a 2x2 step in front of it.
 * Players enter from the step and come back to it.
 */
public final class PortalStructure {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int MAX_CONNECTED = 64;
    /** Server thread only. */
    private static boolean changing;

    public enum Result {
        BUILT, NO_SPACE, TOO_CLOSE, PROTECTED
    }

    private PortalStructure() {
    }

    /** Position {@code side} blocks along the frame, {@code up} blocks high and {@code front} blocks out from it. */
    static BlockPos at(BlockPos corner, Direction facing, int side, int up, int front) {
        return corner.relative(facing.getCounterClockWise(), side).above(up).relative(facing, front);
    }

    static boolean clear(Level level, BlockPos corner, Direction facing) {
        for (int side = 0; side < 4; ++side) {
            for (int up = 0; up < 5; ++up) {
                for (int front = 0; front <= 2; ++front) {
                    BlockPos pos = at(corner, facing, side, up, front);
                    if (level.isOutsideBuildHeight(pos) || !level.getBlockState(pos).canBeReplaced()) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Frame, step and portal blocks. Portal blocks come last so they always find their frame in place. */
    static Map<BlockPos, BlockState> layout(BlockPos corner, Direction facing, BlockState frame, BlockState portal) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int side = 0; side < 4; ++side) {
            for (int up = 0; up < 5; ++up) {
                if (side == 0 || side == 3 || up == 0 || up == 4) {
                    blocks.put(at(corner, facing, side, up, 0), frame);
                }
            }
        }
        for (int side = 1; side <= 2; ++side) {
            for (int front = 1; front <= 2; ++front) {
                blocks.put(at(corner, facing, side, 0, front), frame);
            }
        }
        for (int side = 1; side <= 2; ++side) {
            for (int up = 1; up <= 3; ++up) {
                blocks.put(at(corner, facing, side, up, 0), portal);
            }
        }
        return blocks;
    }

    /** Builds the operator version from {@code /dungeonworld portal}: crying obsidian, with a floor under it. */
    static void buildPermanent(ServerLevel level, BlockPos corner, Direction facing) {
        BlockState obsidian = Blocks.CRYING_OBSIDIAN.defaultBlockState();
        for (int side = 0; side < 4; ++side) {
            for (int front = 0; front <= 2; ++front) {
                level.setBlock(at(corner, facing, side, -1, front), obsidian, Block.UPDATE_ALL);
            }
        }
        layout(corner, facing, obsidian, DungeonWorld.PORTAL.get().defaultBlockState().setValue(PortalBlock.FACING, facing))
            .forEach((pos, state) -> level.setBlock(pos, state, Block.UPDATE_ALL));
    }

    /** Builds the portal-kit version, respecting spawn protection and claim mods. */
    static Result buildCrafted(ServerPlayer player, BlockPos corner, Direction facing) {
        ServerLevel level = player.serverLevel();
        AABB area = fullBlocks(corner, at(corner, facing, 3, 4, 2));
        if (!clear(level, corner, facing) || !level.getEntitiesOfClass(LivingEntity.class, area).isEmpty()) {
            return Result.NO_SPACE;
        }
        if (BlockPos.betweenClosedStream(area.inflate(1.0)).anyMatch(pos -> level.getBlockState(pos).getBlock() instanceof PortalFrameBlock)) {
            return Result.TOO_CLOSE;
        }
        BlockState portal = DungeonWorld.PORTAL.get().defaultBlockState().setValue(PortalBlock.FACING, facing).setValue(PortalBlock.CRAFTED, true);
        Map<BlockPos, BlockState> blocks = layout(corner, facing, DungeonWorld.PORTAL_FRAME.get().defaultBlockState(), portal);
        for (BlockPos pos : blocks.keySet()) {
            if (!level.mayInteract(player, pos)) {
                return Result.PROTECTED;
            }
        }
        List<BlockSnapshot> before = new ArrayList<>();
        blocks.forEach((pos, state) -> {
            before.add(BlockSnapshot.create(level.dimension(), level, pos));
            level.setBlock(pos, state, FLAGS);
        });
        if (ForgeEventFactory.onMultiBlockPlace(player, before, Direction.UP)) {
            Collections.reverse(before);
            changing = true;
            try {
                before.forEach(snapshot -> snapshot.restore(true, false));
            } finally {
                changing = false;
            }
            return Result.PROTECTED;
        }
        blocks.forEach((pos, state) -> level.blockUpdated(pos, state.getBlock()));
        return Result.BUILT;
    }

    private static AABB fullBlocks(BlockPos a, BlockPos b) {
        return new AABB(a).minmax(new AABB(b));
    }

    /** True while this class takes portal blocks away itself, which must not give a kit back for each of them. */
    static boolean changing() {
        return changing;
    }

    /** Removes the rest of a crafted portal after one of its frame blocks is broken, and that block too if asked to. */
    static void collapse(Level level, BlockPos broken, boolean everything) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        seen.add(broken);
        open.add(broken);
        while (!open.isEmpty() && seen.size() < MAX_CONNECTED) {
            BlockPos pos = open.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (partOfCrafted(level.getBlockState(next)) && seen.add(next)) {
                    open.add(next);
                }
            }
        }
        if (!everything) {
            seen.remove(broken);
        }
        changing = true;
        try {
            for (BlockPos pos : seen) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        } finally {
            changing = false;
        }
        for (BlockPos pos : seen) {
            level.blockUpdated(pos, Blocks.AIR);
        }
    }

    static boolean partOfCrafted(BlockState state) {
        return state.getBlock() instanceof PortalFrameBlock
            || state.getBlock() instanceof PortalBlock && state.getValue(PortalBlock.CRAFTED);
    }
}
