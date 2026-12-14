package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.neutral.AbstractHauntedArmor;
import com.goety_tinker.client.MobDrawProgress;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Goety has no pose event. The two isHolding calls test crossbow then bow after guard and charge.
@Mixin(value = AbstractHauntedArmor.class, remap = false)
abstract class HauntedArmorPoseMixin {
    @ModifyExpressionValue(method = "getArmPose", at = {
        @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/common/entities/neutral/AbstractHauntedArmor;isHolding(Ljava/util/function/Predicate;)Z", ordinal = 0),
        @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/common/entities/neutral/AbstractHauntedArmor;m_21093_(Ljava/util/function/Predicate;)Z", ordinal = 0)
    }, require = 1, allow = 1)
    private boolean goety_tinker$holdingCrossbow(boolean original) {
        AbstractHauntedArmor mob = (AbstractHauntedArmor)(Object)this;
        return original || MobDrawProgress.crossbow(mob, mob.getMainHandItem())
            || MobDrawProgress.crossbow(mob, mob.getOffhandItem());
    }

    @ModifyExpressionValue(method = "getArmPose", at = {
        @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/common/entities/neutral/AbstractHauntedArmor;isHolding(Ljava/util/function/Predicate;)Z", ordinal = 1),
        @At(value = "INVOKE", target = "Lcom/Polarice3/Goety/common/entities/neutral/AbstractHauntedArmor;m_21093_(Ljava/util/function/Predicate;)Z", ordinal = 1)
    }, require = 1, allow = 1)
    private boolean goety_tinker$holdingBow(boolean original) {
        AbstractHauntedArmor mob = (AbstractHauntedArmor)(Object)this;
        return original || MobDrawProgress.bow(mob, mob.getMainHandItem())
            || MobDrawProgress.bow(mob, mob.getOffhandItem());
    }
}
