package com.goety_tinker.tinkering;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;

public interface DeathArrowAmmo {
   void goety_tinker$bindAmmo(ItemStack var1, LivingEntity var2);

   void goety_tinker$markSpectral();

   void goety_tinker$defineAmmoData();

   void goety_tinker$writeAmmoData(CompoundTag var1);

   void goety_tinker$clearAmmoData();

   void goety_tinker$readAmmoData(CompoundTag var1);

   ItemStack goety_tinker$pickupItem(ItemStack var1);

   float goety_tinker$waterInertia(float var1);

   float goety_tinker$launchVelocity(float var1);

   float goety_tinker$launchInaccuracy(float var1);

   void goety_tinker$afterLaunch();

   boolean goety_tinker$hasAmmo();

   static int pierceOffset(AbstractArrow arrow) {
      if (arrow instanceof DeathArrowAmmo ammo) {
         if (ammo.goety_tinker$hasAmmo()) {
            return arrow.getPierceLevel();
         }
      }

      return 0;
   }

   static int knockbackOffset(AbstractArrow arrow) {
      if (arrow instanceof DeathArrowAmmo ammo) {
         if (ammo.goety_tinker$hasAmmo()) {
            return arrow.getKnockback();
         }
      }

      return 0;
   }

   boolean goety_tinker$hasReclaimed();

   boolean goety_tinker$captureImpactDiscard();
}
