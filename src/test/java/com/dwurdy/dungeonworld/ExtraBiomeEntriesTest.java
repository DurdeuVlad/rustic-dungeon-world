package com.dwurdy.dungeonworld;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ExtraBiomeEntriesTest {
    @Test
    void parsesIdsAndTags() {
        ExtraBiomeEntries.Parsed parsed = ExtraBiomeEntries.parse(List.of("biomesoplenty:lavender_field", " #c:is_jungle ", "terralith:cave/frostfire_caves"));
        assertEquals(List.of(
                new ExtraBiomeEntries.Entry("biomesoplenty", "lavender_field", false),
                new ExtraBiomeEntries.Entry("c", "is_jungle", true),
                new ExtraBiomeEntries.Entry("terralith", "cave/frostfire_caves", false)), parsed.entries());
        assertTrue(parsed.invalid().isEmpty());
    }

    @Test
    void reportsBadEntriesWithoutDroppingGoodOnes() {
        ExtraBiomeEntries.Parsed parsed = ExtraBiomeEntries.parse(List.of("lavender_field", "BOP:Lavender", "#", "", "minecraft:cherry_grove"));
        assertEquals(List.of(new ExtraBiomeEntries.Entry("minecraft", "cherry_grove", false)), parsed.entries());
        assertEquals(List.of("lavender_field", "BOP:Lavender", "#"), parsed.invalid());
    }

    @Test
    void dropsDuplicates() {
        ExtraBiomeEntries.Parsed parsed = ExtraBiomeEntries.parse(List.of("minecraft:cherry_grove", "minecraft:cherry_grove", "#minecraft:cherry_grove"));
        assertEquals(2, parsed.entries().size());
        assertEquals("#minecraft:cherry_grove", parsed.entries().get(1).toString());
    }

    @Test
    void configValidatorAcceptsOnlyStrings() {
        assertTrue(ExtraBiomeEntries.isString("anything"));
        assertTrue(!ExtraBiomeEntries.isString(5));
    }
}
