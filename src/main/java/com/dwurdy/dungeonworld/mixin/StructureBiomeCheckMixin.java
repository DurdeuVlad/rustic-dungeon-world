package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.NaturalDungeonBiomeSource;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Structures check their start biome in {@code Structure.isValidBiome}, both when generating and when
 * located. In the dungeon dimension, regions that show an extra biome from another mod are checked
 * as the built-in biome they replace, so the dungeon's structures still spawn there.
 */
@Mixin(value = Structure.class)
public abstract class StructureBiomeCheckMixin {
    @WrapOperation(method = "isValidBiome", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/BiomeSource;getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;"))
    private static Holder<Biome> useBaseBiomeForStructures(BiomeSource source, int x, int y, int z, Climate.Sampler sampler, Operation<Holder<Biome>> original) {
        if (source instanceof NaturalDungeonBiomeSource dungeon) {
            return dungeon.structureBiome(x, y, z, sampler);
        }
        return original.call(source, x, y, z, sampler);
    }
}
