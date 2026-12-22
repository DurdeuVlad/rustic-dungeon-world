package com.dwurdy.dungeonworld;

/**
 * Region layout of the dungeon dimension, shared by {@link NaturalDungeonBiomeSource} (biomes) and
 * {@link ForestTerrainMask} (terrain). Plain math with no Minecraft classes, so it is unit tested.
 * Coordinates are quart positions (block / 4); a region cell is 96 quarts across.
 */
public final class DungeonRegionLayout {
    private DungeonRegionLayout() {
    }

    /** Index of the base biome for the region containing quart (x, z). Shared with {@link ForestTerrainMask}. */
    public static int regionIndex(int x, int z, int count) {
        long cell = regionCell(x, z);
        return indexFor(cellX(cell) * 32, cellZ(cell) * 32, count);
    }

    /**
     * Which extra biome the region containing quart (x, z) uses, or -1 to keep its base biome. Uses
     * its own hash streams, so the base layout (and terrain) is the same with or without extras.
     */
    public static int extraSlot(int x, int z, int chancePercent, int extraCount) {
        if (extraCount <= 0 || chancePercent <= 0) {
            return -1;
        }
        long cell = regionCell(x, z);
        int cx = cellX(cell);
        int cz = cellZ(cell);
        if (indexFor((cx + 40503) * 32, (cz - 22381) * 32, 100) >= chancePercent) {
            return -1;
        }
        return indexFor((cx - 9137) * 32, (cz + 61417) * 32, extraCount);
    }

    private static long regionCell(int x, int z) {
        int cellX = Math.floorDiv(x, 96);
        int cellZ = Math.floorDiv(z, 96);
        Neighborhood near = neighborhood(cellX, cellZ);
        double best = Double.MAX_VALUE;
        int chosen = 0;
        for (int i = 0; i < Neighborhood.SIZE; ++i) {
            double distance = near.distanceSquared(i, x, z);
            if (distance < best) {
                best = distance;
                chosen = i;
            }
        }
        int chosenX = cellX - 2 + chosen / 5;
        int chosenZ = cellZ - 2 + chosen % 5;
        return ((long) chosenX << 32) | (chosenZ & 0xFFFFFFFFL);
    }

    /** How much forest terrain (0 to 1) the block column at quart (x, z) gets, blended across region borders. */
    static double forestWeight(double x, double z) {
        Neighborhood near = neighborhood((int) Math.floor(x / 96.0), (int) Math.floor(z / 96.0));
        double forest = Double.POSITIVE_INFINITY;
        double rugged = Double.POSITIVE_INFINITY;
        for (int i = 0; i < Neighborhood.SIZE; ++i) {
            double distance = near.distanceSquared(i, x, z);
            if (near.forest[i]) {
                forest = Math.min(forest, distance);
            } else {
                rugged = Math.min(rugged, distance);
            }
        }
        double t = Math.max(0.0, Math.min(1.0, 0.5 + (Math.sqrt(rugged) - Math.sqrt(forest)) / 64.0));
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * World generation asks about the same few cells millions of times in a row, and hashing the 25
     * cells around a position every time used to take about half of all generation time.
     */
    private static Neighborhood neighborhood(int cellX, int cellZ) {
        Neighborhood[] cache = NEIGHBORHOODS.get();
        int slot = (cellX & 7) << 3 | cellZ & 7;
        Neighborhood near = cache[slot];
        if (near == null || near.cellX != cellX || near.cellZ != cellZ) {
            near = new Neighborhood(cellX, cellZ);
            cache[slot] = near;
        }
        return near;
    }

    private static final ThreadLocal<Neighborhood[]> NEIGHBORHOODS = ThreadLocal.withInitial(() -> new Neighborhood[64]);

    /** Centers of the 5x5 region cells around one cell. */
    private static final class Neighborhood {
        static final int SIZE = 25;
        final int cellX;
        final int cellZ;
        final double[] centerX = new double[SIZE];
        final double[] centerZ = new double[SIZE];
        final boolean[] forest = new boolean[SIZE];

        Neighborhood(int cellX, int cellZ) {
            this.cellX = cellX;
            this.cellZ = cellZ;
            for (int i = 0; i < SIZE; ++i) {
                int cx = cellX - 2 + i / 5;
                int cz = cellZ - 2 + i % 5;
                this.centerX[i] = (double) cx * 96.0 + 12.0 + (double) indexFor(cx * 32, cz * 32, 7200) / 100.0;
                this.centerZ[i] = (double) cz * 96.0 + 12.0 + (double) indexFor(cz * 32 + 3456, cx * 32 - 6784, 7200) / 100.0;
                int biome = indexFor(cx * 32, cz * 32, 4);
                this.forest[i] = biome == 1 || biome == 3;
            }
        }

        double distanceSquared(int i, double x, double z) {
            double dx = x - this.centerX[i];
            double dz = z - this.centerZ[i];
            return dx * dx + dz * dz;
        }
    }

    private static int cellX(long cell) {
        return (int) (cell >> 32);
    }

    private static int cellZ(long cell) {
        return (int) cell;
    }

    public static int indexFor(int x, int z, int count) {
        long hash = (long) Math.floorDiv(x, 32) * -7046029254386353131L ^ (long) Math.floorDiv(z, 32) * -3335678366873096957L ^ 0x6A09E667F3BCC909L;
        hash = (hash ^ hash >>> 30) * -4658895280553007687L;
        hash = (hash ^ hash >>> 27) * -7723592293110705685L;
        hash ^= hash >>> 31;
        return (int) Long.remainderUnsigned(hash, count);
    }
}
