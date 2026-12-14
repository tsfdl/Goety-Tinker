package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.DeathArrowAmmo;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.modifiers.entity.ReusableProjectile;

// Arrow factories and entity persistence have no shared material-ammo hook. Preserve the original projectile.
@Mixin({AbstractArrow.class})
abstract class DeathArrowAmmoAbstractArrowMixin {
   @Shadow
   public AbstractArrow.Pickup pickup;

   @ModifyArg(
      method = {"shoot(DDDFF)V"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V"
),
      index = 3,
      require = 1
   )
   private float goety_tinker$scaleAmmoVelocity(float original) {
      float var10000;
      if (this instanceof DeathArrowAmmo ammo) {
         var10000 = ammo.goety_tinker$launchVelocity(original);
      } else {
         var10000 = original;
      }

      return var10000;
   }

   @ModifyArg(
      method = {"shoot(DDDFF)V"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V"
),
      index = 4,
      require = 1
   )
   private float goety_tinker$scaleAmmoInaccuracy(float original) {
      float var10000;
      if (this instanceof DeathArrowAmmo ammo) {
         var10000 = ammo.goety_tinker$launchInaccuracy(original);
      } else {
         var10000 = original;
      }

      return var10000;
   }

   @Inject(
      method = {"shoot(DDDFF)V"},
      at = {@At("TAIL")},
      require = 1
   )
   private void goety_tinker$runAmmoShotHooks(double x, double y, double z, float velocity, float inaccuracy, CallbackInfo ci) {
      if (this instanceof DeathArrowAmmo ammo) {
         ammo.goety_tinker$afterLaunch();
      }

   }

   @ModifyReturnValue(
      method = {"getWaterInertia()F"},
      at = {@At("RETURN")},
      require = 1
   )
   private float goety_tinker$linkedWaterInertia(float original) {
      if (this instanceof DeathArrowAmmo ammo) {
         float inertia = ammo.goety_tinker$waterInertia(original);
         return Float.compare(inertia, original) != 0 ? inertia : original;
      } else {
         return original;
      }
   }

   @Inject(
      method = {"tickDespawn()V"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 1
   )
   private void goety_tinker$preserveReusableAmmo(CallbackInfo ci) {
      if (this.pickup == Pickup.ALLOWED && this instanceof DeathArrowAmmo && this instanceof ReusableProjectile) {
         ReusableProjectile reusable = (ReusableProjectile)this;
         if (reusable.isReusable()) {
            ci.cancel();
         }
      }

   }

   @WrapWithCondition(
      method = {"onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;discard()V"
)},
      require = 3,
      allow = 3
   )
   private boolean goety_tinker$allowImpactDiscard(AbstractArrow arrow) {
      if (arrow instanceof DeathArrowAmmo ammo) {
         if (ammo.goety_tinker$captureImpactDiscard()) {
            return false;
         }
      }

      return true;
   }

   @Inject(
      method = {"findHitEntity(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/EntityHitResult;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 1
   )
   private void goety_tinker$skipReclaimedHit(Vec3 start, Vec3 end, CallbackInfoReturnable<EntityHitResult> cir) {
      if (this instanceof DeathArrowAmmo ammo) {
         if (ammo.goety_tinker$hasReclaimed()) {
            cir.setReturnValue(null);
         }
      }

   }
}
