package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonRules;
import com.dwurdy.dungeonworld.DungeonWorld;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Forge cancels the break event of adventure-mode players before any listener sees it, so {@link DungeonBreakingMixin} alone is not enough. */
@Mixin(value = ForgeHooks.class, remap = false)
public abstract class DungeonBreakEventMixin {
    @ModifyExpressionValue(method = "onBlockBreakEvent", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;mayBuild()Z", remap = true))
    private static boolean allowDungeonBreaking(boolean mayBuild, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        return mayBuild || DungeonWorld.dungeon(level) && DungeonRules.breakable(level, level.getBlockState(pos).getBlock());
    }
}
