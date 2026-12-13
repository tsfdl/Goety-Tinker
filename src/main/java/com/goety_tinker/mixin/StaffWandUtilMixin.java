package com.goety_tinker.mixin;

import com.Polarice3.Goety.api.magic.ISpell;
import com.Polarice3.Goety.utils.WandUtil;
import com.goety_tinker.StaffInteraction;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WandUtil.class, remap = false)
abstract class StaffWandUtilMixin {
    // Goety also queries the focus directly on use start, before the active stack has been assigned.
    @Inject(method = "getSpell(Lnet/minecraft/world/entity/LivingEntity;)Lcom/Polarice3/Goety/api/magic/ISpell;", at = @At("HEAD"),
            cancellable = true, require = 1, allow = 1)
    private static void goety_tinker$excludeModifierUse(LivingEntity entity, CallbackInfoReturnable<ISpell> cir) {
        if (StaffInteraction.isModifierUse(entity)) cir.setReturnValue(null);
    }
}
