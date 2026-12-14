package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.DeathArrowAmmo;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.tools.modules.ranged.common.PunchModule;

// PunchModule writes an absolute value. Only combine contributions for linked death arrows.
@Mixin(value=PunchModule.class,remap=false)
abstract class DeathArrowPunchMixin {
    @WrapOperation(method="onProjectileShoot",at={@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/AbstractArrow;setKnockback(I)V"),@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/AbstractArrow;m_36735_(I)V")},require=1,allow=1)
    private void goety_tinker$punch(AbstractArrow arrow,int level,Operation<Void> original) {
        original.call(arrow,level + DeathArrowAmmo.knockbackOffset(arrow));
    }
}
