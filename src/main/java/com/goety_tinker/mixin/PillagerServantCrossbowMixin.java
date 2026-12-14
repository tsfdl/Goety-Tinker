package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.PillagerServant;
import com.goety_tinker.compat.ServantCrossbow;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// This shooter overrides vanilla projectile selection. Scope changes to the active Tinker shot.
@Mixin(
   value = {PillagerServant.class},
   remap = false
)
public abstract class PillagerServantCrossbowMixin {
   @ModifyReturnValue(
      method = {"isMainWeapon(Lnet/minecraft/world/item/ItemStack;)Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$offerCrossbow(boolean original, ItemStack weapon) {
      return original || ServantCrossbow.isUsable((PillagerServant)(Object)this, weapon);
   }
}
