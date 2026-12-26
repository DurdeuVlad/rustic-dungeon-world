package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonRules;
import com.dwurdy.dungeonworld.DungeonWorld;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Adventure mode hides the outline of blocks. Show it for the ones a player can break in the dungeon. */
@Mixin(GameRenderer.class)
public abstract class DungeonOutlineMixin {
    @Shadow
    @Final
    Minecraft minecraft;

    @ModifyReturnValue(method = "shouldRenderBlockOutline", at = @At("RETURN"))
    private boolean outlineBreakableBlocks(boolean shown) {
        return shown || !minecraft.options.hideGui && minecraft.gameMode != null && minecraft.gameMode.getPlayerMode() == GameType.ADVENTURE
            && minecraft.level != null && DungeonWorld.dungeon(minecraft.level)
            && minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
            && DungeonRules.breakable(minecraft.level, minecraft.level.getBlockState(hit.getBlockPos()).getBlock());
    }
}
