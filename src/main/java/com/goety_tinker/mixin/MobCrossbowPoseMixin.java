package com.goety_tinker.mixin;

import com.goety_tinker.client.MobDrawProgress;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.piglin.Piglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The two pose selectors hard-code CrossbowItem. Extend only isHolding, not their priority order.
@Mixin(value = {Pillager.class, Piglin.class}, remap = false)
abstract class MobCrossbowPoseMixin {
    @ModifyExpressionValue(method = {
        "getArmPose()Lnet/minecraft/world/entity/monster/AbstractIllager$IllagerArmPose;",
        "m_6768_()Lnet/minecraft/world/entity/monster/AbstractIllager$IllagerArmPose;",
        "getArmPose()Lnet/minecraft/world/entity/monster/piglin/PiglinArmPose;",
        "m_6389_()Lnet/minecraft/world/entity/monster/piglin/PiglinArmPose;"
    }, at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Pillager;isHolding(Ljava/util/function/Predicate;)Z"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Pillager;m_21093_(Ljava/util/function/Predicate;)Z"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/piglin/Piglin;isHolding(Ljava/util/function/Predicate;)Z"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/piglin/Piglin;m_21093_(Ljava/util/function/Predicate;)Z")
    }, require = 1, allow = 1)
    private boolean goety_tinker$holdingCrossbow(boolean original) {
        Mob mob = (Mob)(Object)this;
        return original || MobDrawProgress.crossbow(mob, mob.getMainHandItem())
            || MobDrawProgress.crossbow(mob, mob.getOffhandItem());
    }
}
