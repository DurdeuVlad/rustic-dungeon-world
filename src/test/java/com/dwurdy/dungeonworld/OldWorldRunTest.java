package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.Test;

/** Player files written by Dungeon World for Forge on Minecraft 1.20.1. */
class OldWorldRunTest {
    private static final String OLD = "{ForgeData:{dungeonworld:{endsAt:1798229745083L,previousMode:\"survival\",hasReturn:1b}}}";

    @Test
    void takesOverTheRun() throws Exception {
        CompoundTag current = new CompoundTag();
        OldWorldRun.adopt(current, TagParser.parseTag(OLD), "dungeonworld");
        assertEquals(1798229745083L, current.getCompound("dungeonworld").getLong("endsAt"));
        assertEquals("survival", current.getCompound("dungeonworld").getString("previousMode"));
    }

    @Test
    void keepsWhatThePlayerHasHere() throws Exception {
        CompoundTag current = TagParser.parseTag("{dungeonworld:{cooldownUntil:5L}}");
        OldWorldRun.adopt(current, TagParser.parseTag(OLD), "dungeonworld");
        assertEquals(TagParser.parseTag("{dungeonworld:{cooldownUntil:5L}}"), current);
    }

    @Test
    void leavesOtherPlayersAlone() throws Exception {
        CompoundTag current = new CompoundTag();
        OldWorldRun.adopt(current, TagParser.parseTag("{ForgeData:{othermod:{x:1b}}}"), "dungeonworld");
        assertTrue(current.isEmpty());
    }
}
