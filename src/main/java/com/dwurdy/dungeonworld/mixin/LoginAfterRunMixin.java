package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonWorld;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Someone who logged off in the dungeon and comes back after their run is over joins at their portal
 * right away. Joining in the dungeon first would, after a reset, generate that spot while the server waits.
 */
@Mixin(PlayerList.class)
public abstract class LoginAfterRunMixin {
    @ModifyReturnValue(method = "load", at = @At("RETURN"))
    private Optional<CompoundTag> dungeonworld$joinAtPortal(Optional<CompoundTag> saved, ServerPlayer player) {
        saved.ifPresent(tag -> DungeonWorld.joinAtPortal(player, tag));
        return saved;
    }
}
