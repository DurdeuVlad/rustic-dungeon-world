package com.dwurdy.dungeonworld.mixin;

import com.dwurdy.dungeonworld.DungeonSettings;
import com.dwurdy.dungeonworld.DungeonWorld;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class MobSunlightMixin {
    @Inject(method = "isSunBurnTick", at = @At("HEAD"), cancellable = true)
    private void dungeonSunProtection(CallbackInfoReturnable<Boolean> cir) {
        Mob mob = (Mob) (Object) this;
        if (mob instanceof Enemy && DungeonWorld.dungeon(mob.level()) && !DungeonSettings.MOBS_BURN.get()) {
            cir.setReturnValue(false);
        }
    }
}
