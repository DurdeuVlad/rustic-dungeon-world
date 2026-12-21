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
        double best = Double.MAX_VALUE;
        int chosenX = cellX;
        int chosenZ = cellZ;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                int cx = cellX + dx;
                int cz = cellZ + dz;
                double px = (double) cx * 96.0 + 12.0 + (double) indexFor(cx * 32, cz * 32, 7200) / 100.0;
                double pz = (double) cz * 96.0 + 12.0 + (double) indexFor(cz * 32 + 3456, cx * 32 - 6784, 7200) / 100.0;
                double distance = ((double) x - px) * ((double) x - px) + ((double) z - pz) * ((double) z - pz);
                if (!(distance < best)) {
                    continue;
                }
                best = distance;
                chosenX = cx;
                chosenZ = cz;
            }
        }
        return ((long) chosenX << 32) | (chosenZ & 0xFFFFFFFFL);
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
