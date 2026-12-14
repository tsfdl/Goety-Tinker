package com.goety_tinker.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public interface GhostArrowMaterialAmmo {
   void goety_tinker$bindMaterialAmmo(ItemStack var1, LivingEntity var2);

   float goety_tinker$materialVelocity(LivingEntity var1);

   float goety_tinker$materialInaccuracy(LivingEntity var1);

   void goety_tinker$launchMaterialAmmo(LivingEntity var1, Runnable var2);
}
