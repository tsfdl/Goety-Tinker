package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.PillagerServant;
import com.Polarice3.Goety.common.entities.neutral.AbstractSkeletonPillager;
import com.goety_tinker.compat.ServantCrossbow;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// This shooter overrides vanilla projectile selection. Scope changes to the active Tinker shot.
@Mixin(
   value = {PillagerServant.class, AbstractSkeletonPillager.class},
   remap = false
)
public abstract class ServantCrossbowAttackMixin {
   @ModifyExpressionValue(
      method = {"reassessWeaponGoal()V"},
      at = {@At("MIXINEXTRAS:EXPRESSION")},
      require = 1,
      allow = 1
   )
   @Definition(
      id = "Crossbow",
      type = {CrossbowItem.class}
   )
   @Expression({"? instanceof Crossbow"})
   private boolean goety_tinker$chooseCrossbowGoal(boolean original) {
      LivingEntity shooter = (LivingEntity)(Object)this;
      return original || ServantCrossbow.isUsable(shooter, shooter.getMainHandItem()) || ServantCrossbow.isUsable(shooter, shooter.getOffhandItem());
   }

   @ModifyReturnValue(
      method = {"canFireProjectileWeapon(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z", "m_5886_(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$canFire(boolean original, ProjectileWeaponItem item) {
      return original || ServantCrossbow.supports((LivingEntity)(Object)this) && ServantCrossbow.isCrossbow(item);
   }

}
