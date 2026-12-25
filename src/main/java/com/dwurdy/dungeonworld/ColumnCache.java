package com.dwurdy.dungeonworld;

import com.mojang.serialization.Codec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Density function that remembers its argument per block column, for arguments that do not depend on
 * height. Vanilla's cache_2d only remembers the last column, which does not help while a chunk is
 * filled layer by layer.
 */
public final class ColumnCache implements DensityFunction {
    public static final Codec<ColumnCache> CODEC = DensityFunction.HOLDER_HELPER_CODEC.fieldOf("argument").xmap(ColumnCache::new, cache -> cache.argument).codec();
    private static final int MASK = 15;

    private final DensityFunction argument;
    /** Immutable entries, so threads that share an instance only ever compute a column twice. */
    private final Entry[] entries = new Entry[(MASK + 1) * (MASK + 1)];

    public ColumnCache(DensityFunction argument) {
        this.argument = argument;
    }

    @Override
    public double compute(FunctionContext context) {
        int x = context.blockX();
        int z = context.blockZ();
        int slot = (x & MASK) << 4 | z & MASK;
        Entry entry = this.entries[slot];
        if (entry == null || entry.x != x || entry.z != z) {
            entry = new Entry(x, z, this.argument.compute(context));
            this.entries[slot] = entry;
        }
        return entry.value;
    }

    @Override
    public void fillArray(double[] values, ContextProvider provider) {
        provider.fillAllDirectly(values, this);
    }

    /** Called once per generated chunk, so every chunk gets its own cache. */
    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new ColumnCache(this.argument.mapAll(visitor)));
    }

    @Override
    public double minValue() {
        return this.argument.minValue();
    }

    @Override
    public double maxValue() {
        return this.argument.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return KeyDispatchDataCodec.of(CODEC);
    }

    private record Entry(int x, int z, double value) {
    }
}
