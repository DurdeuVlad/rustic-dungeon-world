package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DungeonRegionLayoutTest {
    /** Verbatim copy of 1.1.0's NaturalDungeonBiomeSource.regionIndex: existing worlds must not change. */
    private static int regionIndex110(int x, int z, int count) {
        int cellX = Math.floorDiv(x, 96);
        int cellZ = Math.floorDiv(z, 96);
        double best = Double.MAX_VALUE;
        int chosenX = cellX;
        int chosenZ = cellZ;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                double pz;
                int cx = cellX + dx;
                int cz = cellZ + dz;
                double px = (double) cx * 96.0 + 12.0 + (double) DungeonRegionLayout.indexFor(cx * 32, cz * 32, 7200) / 100.0;
                double distance = ((double) x - px) * ((double) x - px) + ((double) z - (pz = (double) cz * 96.0 + 12.0 + (double) DungeonRegionLayout.indexFor(cz * 32 + 3456, cx * 32 - 6784, 7200) / 100.0)) * ((double) z - pz);
                if (!(distance < best)) continue;
                best = distance;
                chosenX = cx;
                chosenZ = cz;
            }
        }
        return DungeonRegionLayout.indexFor(chosenX * 32, chosenZ * 32, count);
    }

    @Test
    void baseLayoutIsUnchangedFrom110() {
        for (int x = -3000; x <= 3000; x += 37) {
            for (int z = -3000; z <= 3000; z += 41) {
                assertEquals(regionIndex110(x, z, 4), DungeonRegionLayout.regionIndex(x, z, 4), "quart " + x + "," + z);
            }
        }
    }

    /** Verbatim copy of 1.2.1's ForestTerrainMask.weight: existing terrain must not change. */
    private static double weight121(int blockX, int blockZ) {
        double x = (double)blockX / 4.0;
        double z = (double)blockZ / 4.0;
        int cellX = (int)Math.floor(x / 96.0);
        int cellZ = (int)Math.floor(z / 96.0);
        double forest = Double.POSITIVE_INFINITY;
        double rugged = Double.POSITIVE_INFINITY;
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                int cx = cellX + dx;
                int cz = cellZ + dz;
                double px = (double)cx * 96.0 + 12.0 + (double)DungeonRegionLayout.indexFor(cx * 32, cz * 32, 7200) / 100.0;
                double pz = (double)cz * 96.0 + 12.0 + (double)DungeonRegionLayout.indexFor(cz * 32 + 3456, cx * 32 - 6784, 7200) / 100.0;
                double distance = Math.hypot(x - px, z - pz);
                int biome = DungeonRegionLayout.indexFor(cx * 32, cz * 32, 4);
                if (biome == 1 || biome == 3) {
                    forest = Math.min(forest, distance);
                    continue;
                }
                rugged = Math.min(rugged, distance);
            }
        }
        double t = Math.max(0.0, Math.min(1.0, 0.5 + (rugged - forest) / 64.0));
        return t * t * (3.0 - 2.0 * t);
    }

    @Test
    void terrainIsUnchangedFrom121() {
        for (int x = -12000; x <= 12000; x += 97) {
            for (int z = -12000; z <= 12000; z += 101) {
                assertEquals(weight121(x, z), DungeonRegionLayout.forestWeight(x / 4.0, z / 4.0), 1.0e-9, "block " + x + "," + z);
            }
        }
    }

    @Test
    void noExtrasMeansNoReplacement() {
        for (int x = -2000; x <= 2000; x += 53) {
            for (int z = -2000; z <= 2000; z += 59) {
                assertEquals(-1, DungeonRegionLayout.extraSlot(x, z, 35, 0));
                assertEquals(-1, DungeonRegionLayout.extraSlot(x, z, 0, 5));
            }
        }
    }

    @Test
    void fullChanceAlwaysPicksAValidExtra() {
        for (int x = -2000; x <= 2000; x += 53) {
            for (int z = -2000; z <= 2000; z += 59) {
                int slot = DungeonRegionLayout.extraSlot(x, z, 100, 3);
                assertTrue(slot >= 0 && slot < 3, "slot " + slot);
            }
        }
    }

    @Test
    void oneRegionGetsOneBiome() {
        for (int x = -500; x < 500; x += 11) {
            for (int z = -500; z < 500; z += 13) {
                assertEquals(DungeonRegionLayout.extraSlot(x, z, 50, 7), DungeonRegionLayout.extraSlot(x, z, 50, 7), "deterministic");
            }
        }
        // Neighbouring quarts are almost always in the same region, so they almost always agree.
        int same = 0;
        int total = 0;
        for (int x = -1000; x < 1000; x += 7) {
            for (int z = -1000; z < 1000; z += 7) {
                total++;
                if (DungeonRegionLayout.extraSlot(x, z, 50, 7) == DungeonRegionLayout.extraSlot(x + 1, z, 50, 7)) {
                    same++;
                }
            }
        }
        assertTrue(same > total * 0.97, same + "/" + total);
    }

    @Test
    void chanceIsRoughlyRespectedAndExtrasMixWithEveryBase() {
        int regions = 0;
        int replaced = 0;
        Set<Integer> basesReplaced = new HashSet<>();
        int[] perSlot = new int[4];
        // One sample per region cell centre area: step by 96 quarts.
        for (int cx = -60; cx < 60; cx++) {
            for (int cz = -60; cz < 60; cz++) {
                int x = cx * 96 + 12;
                int z = cz * 96 + 12;
                regions++;
                int slot = DungeonRegionLayout.extraSlot(x, z, 35, 4);
                if (slot >= 0) {
                    replaced++;
                    perSlot[slot]++;
                    basesReplaced.add(DungeonRegionLayout.regionIndex(x, z, 4));
                }
            }
        }
        double ratio = replaced / (double) regions;
        assertTrue(ratio > 0.30 && ratio < 0.40, "ratio " + ratio);
        assertEquals(Set.of(0, 1, 2, 3), basesReplaced, "extras appear over every terrain type");
        for (int n : perSlot) {
            assertTrue(n > replaced / 4 * 0.8, "each extra biome is used: " + java.util.Arrays.toString(perSlot));
        }
    }
}
