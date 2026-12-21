package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonWorld;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets adventure-mode players place ladders and scaffolding in the dungeon. Stacks with other mods' hooks. */
@Mixin(value = CommonHooks.class, remap = false)
public abstract class DungeonClimbingHooksMixin {
    @ModifyExpressionValue(method = "onPlaceItemIntoWorld", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/player/Abilities;mayBuild:Z"))
    private static boolean allowDungeonClimbing(boolean mayBuild, @Local(argsOnly = true) UseOnContext context) {
        if (mayBuild || !DungeonWorld.dungeon(context.getLevel())) {
            return mayBuild;
        }
        ItemStack stack = context.getItemInHand();
        return stack.is(Items.LADDER) || stack.is(Items.SCAFFOLDING);
    }
}
