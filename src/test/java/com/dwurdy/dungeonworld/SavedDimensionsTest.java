package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

class SavedDimensionsTest {
    @Test
    void onlyOurDimensionIsLeftOut() {
        CompoundTag dimensions = new CompoundTag();
        for (String name : List.of("minecraft:overworld", "dungeonworld:dungeon", "other:dungeon")) {
            dimensions.put(name, new CompoundTag());
        }
        CompoundTag settings = new CompoundTag();
        settings.put("dimensions", dimensions);
        CompoundTag levelData = new CompoundTag();
        levelData.put("WorldGenSettings", settings);

        SavedDimensions.leaveOutDungeon(levelData);

        assertEquals(Set.of("minecraft:overworld", "other:dungeon"), dimensions.getAllKeys());
    }

    @Test
    void dataWithoutDimensionsStaysAsItIs() {
        CompoundTag levelData = new CompoundTag();
        SavedDimensions.leaveOutDungeon(levelData);
        assertTrue(levelData.isEmpty());
    }
}
