package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonFeatureProtection;
import com.dwurdy.dungeonworld.DungeonWorld;
import com.dwurdy.dungeonworld.StructurePolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlacedFeature.class)
public abstract class FeatureGenerationMixin {
    @Inject(method = {"place", "placeWithBiomeCheck"}, at = @At("HEAD"), cancellable = true)
    private void filterDungeonFeatures(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        // Runs for every feature of every dimension: leave before any registry lookup outside the dungeon.
        if (!DungeonWorld.dungeon(level.getLevel())) {
            return;
        }
        Registry<PlacedFeature> registry = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        PlacedFeature feature = (PlacedFeature) (Object) this;
        if (StructurePolicy.blockedFeature(registry, feature) || DungeonFeatureProtection.blocked(level, pos, registry.getKey(feature))) {
            cir.setReturnValue(false);
        }
    }
}
