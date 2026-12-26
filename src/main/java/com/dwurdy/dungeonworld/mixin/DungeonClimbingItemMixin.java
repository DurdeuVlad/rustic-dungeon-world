package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonRules;
import com.dwurdy.dungeonworld.DungeonWorld;
import net.minecraft.core.Registry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class DungeonClimbingItemMixin {
    @Inject(method = "hasAdventureModePlaceTagForBlock", at = @At("HEAD"), cancellable = true)
    private void allowDungeonClimbing(Registry<Block> blocks, BlockInWorld target, CallbackInfoReturnable<Boolean> cir) {
        if (target.getLevel() instanceof Level level && DungeonWorld.dungeon(level) && DungeonRules.placeable(level, (ItemStack) (Object) this)) {
            cir.setReturnValue(true);
        }
    }
}
