package com.goety_tinker.mixin;

import com.Polarice3.Goety.utils.MobUtil;
import com.goety_tinker.StaffInteraction;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MobUtil.class, remap = false)
abstract class StaffMobUtilMixin {
    // Goety sees any held IWand as a cast. Item lifecycle overrides cannot change this static query.
    @Inject(method = "isSpellCasting(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1)
    private static void goety_tinker$excludeModifierUse(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (StaffInteraction.isModifierUse(entity)) cir.setReturnValue(false);
    }
}
