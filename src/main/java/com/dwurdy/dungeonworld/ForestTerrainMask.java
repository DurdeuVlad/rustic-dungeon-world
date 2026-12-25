package com.dwurdy.dungeonworld;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Arrays;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Density function: how much of the smoother forest terrain a column gets instead of the rugged one. */
public final class ForestTerrainMask
implements DensityFunction.SimpleFunction {
    public static final Codec<ForestTerrainMask> CODEC = MapCodec.unit(new ForestTerrainMask()).codec();

    public double compute(DensityFunction.FunctionContext context) {
        return ForestTerrainMask.weight(context.blockX(), context.blockZ());
    }

    static double weight(int blockX, int blockZ) {
        Columns columns = COLUMNS.get();
        long key = (long) blockX << 32 | blockZ & 0xFFFFFFFFL;
        int slot = (blockX & 63) << 6 | blockZ & 63;
        if (columns.keys[slot] != key) {
            columns.keys[slot] = key;
            columns.weights[slot] = DungeonRegionLayout.forestWeight(blockX / 4.0, blockZ / 4.0);
        }
        return columns.weights[slot];
    }

    /** The weight is the same at every height, and generation asks for it at every height of a column. */
    private static final ThreadLocal<Columns> COLUMNS = ThreadLocal.withInitial(Columns::new);

    private static final class Columns {
        final long[] keys = new long[64 * 64];
        final double[] weights = new double[64 * 64];

        Columns() {
            Arrays.fill(this.keys, Long.MIN_VALUE);
        }
    }

    public double minValue() {
        return 0.0;
    }

    public double maxValue() {
        return 1.0;
    }

    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return KeyDispatchDataCodec.of(CODEC);
    }
}

