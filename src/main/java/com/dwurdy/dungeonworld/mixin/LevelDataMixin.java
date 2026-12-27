package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.SavedDimensions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What the game writes into level.dat. Forge has no event that can change it. */
@Mixin(PrimaryLevelData.class)
abstract class LevelDataMixin {
    @Inject(method = "createTag", at = @At("RETURN"))
    private void dungeonworld$leaveOutDimension(CallbackInfoReturnable<CompoundTag> saved) {
        SavedDimensions.leaveOutDungeon(saved.getReturnValue());
    }
}
