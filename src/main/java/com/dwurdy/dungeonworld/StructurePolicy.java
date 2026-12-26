package com.dwurdy.dungeonworld;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.BiomeSource;

/** Keeps the structures and features listed in the config out of the dungeon. */
public final class StructurePolicy {
    private StructurePolicy() {
    }

    public static boolean dungeonSource(BiomeSource source) {
        return source instanceof NaturalDungeonBiomeSource || !source.possibleBiomes().isEmpty() && source.possibleBiomes().stream().allMatch(b -> b.unwrapKey().map(k -> k.location().getNamespace().equals("dungeonworld")).orElse(false));
    }

    public static <T> boolean blockedStructure(Registry<T> registry, T structure) {
        return blocked(DungeonSettings.NO_STRUCTURES.get(), registry, structure);
    }

    public static <T> boolean blockedFeature(Registry<T> registry, T feature) {
        return blocked(DungeonSettings.NO_FEATURES.get(), registry, feature);
    }

    private static <T> boolean blocked(IdList list, Registry<T> registry, T value) {
        ResourceLocation id = registry.getKey(value);
        return id != null && list.matches(id, tag -> registry.wrapAsHolder(value).is(TagKey.create(registry.key(), tag)));
    }
}
