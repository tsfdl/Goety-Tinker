package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.DeathArrowAmmo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.tools.modules.ranged.common.ArrowPierceModule;

// The launcher and ammo hooks both set the level. Preserve the first contribution on bound arrows.
@Mixin(value=ArrowPierceModule.class,remap=false)
abstract class DeathArrowPierceMixin {
    @WrapOperation(method="onProjectileShoot",at={@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/AbstractArrow;setPierceLevel(B)V"),@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/AbstractArrow;m_36767_(B)V")},require=1,allow=1)
    private void goety_tinker$pierce(AbstractArrow arrow,byte level,Operation<Void> original) {
        original.call(arrow,(byte)Math.min(Byte.MAX_VALUE,level + DeathArrowAmmo.pierceOffset(arrow)));
    }
}
