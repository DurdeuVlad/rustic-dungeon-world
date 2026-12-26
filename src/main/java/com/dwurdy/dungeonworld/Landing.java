package com.dwurdy.dungeonworld;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** The platform where every expedition starts. */
public final class Landing {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("dungeonworld_landing", Comparator.comparingLong(ChunkPos::toLong), 600);
    private static final int MARKER_Y = 300;
    private static final int RADIUS = 2;
    private static final int STEP = 96;
    private static final int MAX_RINGS = 40;
    private static BlockPos column;

    private Landing() {
    }

    static void clear() {
        column = null;
    }

    /**
     * Column of the platform: the closest spot to 0, 0 that is not in an ocean. It follows from the
     * world seed, so it is the same after every restart and nothing has to be saved.
     */
    static BlockPos column(ServerLevel level) {
        if (column == null) {
            column = findLand(level);
        }
        return column;
    }

    private static BlockPos findLand(ServerLevel level) {
        if (level.getChunkSource().getGenerator().getBiomeSource() instanceof NaturalDungeonBiomeSource source) {
            Climate.Sampler sampler = level.getChunkSource().randomState().sampler();
            for (int ring = 0; ring <= MAX_RINGS; ++ring) {
                for (int x = -ring; x <= ring; ++x) {
                    for (int z = -ring; z <= ring; ++z) {
                        if (Math.max(Math.abs(x), Math.abs(z)) == ring && land(source, sampler, x * STEP, z * STEP)) {
                            return new BlockPos(x * STEP, 0, z * STEP);
                        }
                    }
                }
            }
        }
        return BlockPos.ZERO;
    }

    private static boolean land(NaturalDungeonBiomeSource source, Climate.Sampler sampler, int x, int z) {
        for (int dx = -32; dx <= 32; dx += 32) {
            for (int dz = -32; dz <= 32; dz += 32) {
                if (source.isOcean(x + dx, z + dz, sampler)) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * True once the chunks around the platform are generated. Until then this asks for them in the
     * background: generating them on the spot froze the whole server for seconds on the first visit.
     */
    public static boolean prepare(ServerLevel level) {
        ChunkPos center = new ChunkPos(column(level));
        boolean ready = true;
        for (int x = -RADIUS; x <= RADIUS; ++x) {
            for (int z = -RADIUS; z <= RADIUS; ++z) {
                // Distance 0 generates the chunk without ticking it: a ticking chunk can wait for an unfinished neighbour.
                ChunkPos chunk = new ChunkPos(center.x + x, center.z + z);
                level.getChunkSource().addRegionTicket(TICKET, chunk, 0, chunk);
                ready &= level.getChunkSource().getChunkNow(chunk.x, chunk.z) != null;
            }
        }
        return ready;
    }

    /** The lodestones the platform is found by. Players never get to break them, whatever the config allows. */
    static boolean isCenter(ServerLevel level, BlockPos pos) {
        BlockPos center = column(level);
        return pos.getX() == center.getX() && pos.getZ() == center.getZ() && level.getBlockState(pos).is(Blocks.LODESTONE);
    }

    /** Forgets that the platform was built, so {@link #place} builds it again. */
    public static void reset(ServerLevel level) {
        level.setBlock(column(level).atY(MARKER_Y), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** The position players arrive at, building the platform on the first visit. Null if it was destroyed. */
    public static BlockPos place(ServerLevel level) {
        BlockPos center = column(level);
        BlockPos marker = center.atY(MARKER_Y);
        if (!level.getBlockState(marker).is(Blocks.LODESTONE)) {
            BlockPos floor = center.atY(Math.min(290, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.getX(), center.getZ())));
            level.setBlock(marker, Blocks.LODESTONE.defaultBlockState(), Block.UPDATE_ALL);
            for (int x = -3; x <= 3; ++x) {
                for (int z = -3; z <= 3; ++z) {
                    level.setBlock(floor.offset(x, 0, z), Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
                    for (int up = 1; up <= 3; ++up) {
                        level.setBlock(floor.offset(x, up, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    }
                }
            }
            level.setBlock(floor, Blocks.LODESTONE.defaultBlockState(), Block.UPDATE_ALL);
        }
        for (int y = 290; y >= -60; --y) {
            if (level.getBlockState(center.atY(y - 1)).is(Blocks.LODESTONE)) {
                return center.atY(y);
            }
        }
        return null;
    }
}
