package com.goety_tinker.mixin;

import com.goety_tinker.client.MobDrawProgress;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla queries CrossbowItem directly. Change only the divisor, never the model's handedness.
@Mixin(value = AnimationUtils.class, remap = false)
abstract class MobCrossbowChargeMixin {
    @ModifyExpressionValue(method = {
        "animateCrossbowCharge(Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/world/entity/LivingEntity;Z)V",
        "m_102086_(Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/world/entity/LivingEntity;Z)V"
    }, at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;getChargeDuration(Lnet/minecraft/world/item/ItemStack;)I"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/item/CrossbowItem;m_40939_(Lnet/minecraft/world/item/ItemStack;)I")
    }, require = 1, allow = 1)
    private static int goety_tinker$duration(int original, ModelPart right, ModelPart left, LivingEntity entity, boolean rightHanded) {
        if (entity instanceof Mob mob && mob.isUsingItem() && MobDrawProgress.crossbow(mob, mob.getUseItem())) {
            return MobDrawProgress.duration(mob, mob.getUseItem());
        }
        return original;
    }
}
