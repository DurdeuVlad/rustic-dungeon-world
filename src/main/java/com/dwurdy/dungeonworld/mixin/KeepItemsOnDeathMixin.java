package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.PlayerRules;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** keepInventoryOnDeath: answers like the gamerule keepInventory, but only for deaths in the dungeon. */
@Mixin(Player.class)
public abstract class KeepItemsOnDeathMixin {
    private static final String RULE = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z";

    @ModifyExpressionValue(method = "dropEquipment", at = @At(value = "INVOKE", target = RULE))
    private boolean keepItems(boolean keep) {
        Player player = (Player) (Object) this;
        if (PlayerRules.keepsItems(player)) {
            PlayerRules.markKept(player);
            return true;
        }
        return keep;
    }

    @ModifyExpressionValue(method = "getBaseExperienceReward", at = @At(value = "INVOKE", target = RULE))
    private boolean keepExperience(boolean keep) {
        return keep || PlayerRules.keepsItems((Player) (Object) this);
    }
}
