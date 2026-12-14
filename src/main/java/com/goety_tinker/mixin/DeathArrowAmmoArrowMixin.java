package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.DeathArrowAmmo;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Arrow factories and entity persistence have no shared material-ammo hook. Preserve the original projectile.
@Mixin({Arrow.class})
abstract class DeathArrowAmmoArrowMixin {
   @Inject(
      method = {"defineSynchedData()V"},
      at = {@At("TAIL")},
      require = 1
   )
   private void goety_tinker$defineLinkedAmmo(CallbackInfo ci) {
      if (this instanceof DeathArrowAmmo ammo) {
         ammo.goety_tinker$defineAmmoData();
      }

   }

   @ModifyReturnValue(
      method = {"getPickupItem()Lnet/minecraft/world/item/ItemStack;"},
      at = {@At("RETURN")},
      require = 1
   )
   private ItemStack goety_tinker$pickupLinkedAmmo(ItemStack original) {
      if (this instanceof DeathArrowAmmo ammo) {
         ItemStack pickup = ammo.goety_tinker$pickupItem(original);
         if (pickup != original) {
            return pickup;
         }
      }

      return original;
   }

   @Inject(
      method = {"addAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At("TAIL")},
      require = 1
   )
   private void goety_tinker$saveLinkedAmmo(CompoundTag tag, CallbackInfo ci) {
      if (this instanceof DeathArrowAmmo ammo) {
         ammo.goety_tinker$writeAmmoData(tag);
      }

   }

   @Inject(
      method = {"readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At("HEAD")},
      require = 1
   )
   private void goety_tinker$clearLinkedAmmo(CompoundTag tag, CallbackInfo ci) {
      if (this instanceof DeathArrowAmmo ammo) {
         ammo.goety_tinker$clearAmmoData();
      }

   }

   @Inject(
      method = {"readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At("TAIL")},
      require = 1
   )
   private void goety_tinker$loadLinkedAmmo(CompoundTag tag, CallbackInfo ci) {
      if (this instanceof DeathArrowAmmo ammo) {
         ammo.goety_tinker$readAmmoData(tag);
      }

   }
}
