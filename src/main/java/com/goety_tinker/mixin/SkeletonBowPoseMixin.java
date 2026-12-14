package com.goety_tinker.mixin;

import com.goety_tinker.client.MobDrawProgress;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Both vanilla main-hand checks compare Items.BOW directly; no pose tag or event is consulted.
@Mixin(value = SkeletonModel.class, remap = false)
abstract class SkeletonBowPoseMixin {
    @ModifyExpressionValue(method = {
        "prepareMobModel(Lnet/minecraft/world/entity/Mob;FFF)V", "m_6839_(Lnet/minecraft/world/entity/Mob;FFF)V",
        "setupAnim(Lnet/minecraft/world/entity/Mob;FFFFF)V", "m_6973_(Lnet/minecraft/world/entity/Mob;FFFFF)V"
    }, at = {
        @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"),
        @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_150930_(Lnet/minecraft/world/item/Item;)Z")
    }, require = 2, allow = 2)
    private boolean goety_tinker$mainBow(boolean original, Mob mob) {
        return original || MobDrawProgress.bow(mob, mob.getMainHandItem());
    }
}
