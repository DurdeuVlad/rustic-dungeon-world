package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.PlayerRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Hands over what {@link KeepItemsOnDeathMixin} kept. */
@Mixin(ServerPlayer.class)
public abstract class KeepItemsOnRespawnMixin {
    @ModifyExpressionValue(method = "restoreFrom", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean giveBackItems(boolean keep, @Local(argsOnly = true) ServerPlayer died) {
        return keep || PlayerRules.kept(died);
    }
}
