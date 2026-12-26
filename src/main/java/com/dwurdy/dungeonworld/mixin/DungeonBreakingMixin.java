package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonRules;
import com.dwurdy.dungeonworld.DungeonWorld;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets adventure-mode players break the blocks from the config in the dungeon. Runs on both sides: the client decides whether to start digging. */
@Mixin(Player.class)
public abstract class DungeonBreakingMixin {
    @ModifyReturnValue(method = "blockActionRestricted", at = @At("RETURN"))
    private boolean allowDungeonBreaking(boolean restricted, Level level, BlockPos pos, GameType mode) {
        return restricted && !(mode == GameType.ADVENTURE && DungeonWorld.dungeon(level) && DungeonRules.breakable(level, level.getBlockState(pos).getBlock()));
    }
}
