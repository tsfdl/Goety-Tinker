package com.goety_tinker.mixin;

import com.goety_tinker.compat.ServantCrossbow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The brain checks range before starting the behavior. Its vanilla check excludes modifiable launchers.
@Mixin(BehaviorUtils.class)
abstract class CrossbowRangeMixin {
    @ModifyExpressionValue(method="isWithinAttackRange", at=@At(value="INVOKE", target="Lnet/minecraft/world/entity/Mob;canFireProjectileWeapon(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z"),require=1)
    private static boolean goety_tinker$range(boolean original, Mob mob) {
        return original || ServantCrossbow.isUsable(mob, mob.getMainHandItem());
    }
}
