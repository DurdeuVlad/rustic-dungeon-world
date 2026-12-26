package com.dwurdy.dungeonworld.mixin.compat;

import com.dwurdy.dungeonworld.DungeonSettings;
import com.dwurdy.dungeonworld.DungeonWorld;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Born in Chaos undead don't burn under the dungeon sky. */
@Mixin(targets = {
    "net.mcreator.borninchaosv.procedures.DecayingZombiePriObnovlieniiTaktaSushchnostiProcedure",
    "net.mcreator.borninchaosv.procedures.DecrepitSkeletonPriObnovlieniiTaktaSushchnostiProcedure",
    "net.mcreator.borninchaosv.procedures.RestlessSpiritPriObnovlieniiTaktaSushchnostiProcedure",
    "net.mcreator.borninchaosv.procedures.SiameseskeletonsticProcedure"
}, remap = false)
public abstract class BornSunlightMixin {
    @WrapOperation(method = "execute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;igniteForSeconds(F)V"), remap = false)
    private static void preventDungeonSunFire(Entity entity, float seconds, Operation<Void> original) {
        if (!DungeonWorld.dungeon(entity.level()) || DungeonSettings.MOBS_BURN.get()) {
            original.call(entity, seconds);
        }
    }
}
