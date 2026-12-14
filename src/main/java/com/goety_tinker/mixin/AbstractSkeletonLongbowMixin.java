package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// This shooter overrides vanilla projectile selection. Scope changes to the active Tinker shot.
@Mixin({AbstractSkeleton.class})
public abstract class AbstractSkeletonLongbowMixin {
   @WrapOperation(
      method = {"reassessWeaponGoal()V"},
      at = {@At(
   value = "INVOKE",
   remap = false,
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$selectBow(LivingEntity shooter, Predicate<Item> vanillaBow, Operation<InteractionHand> original) {
      ItemStack main = shooter.getMainHandItem();
      if (MobLongbow.supports(shooter) && MobLongbow.isUsable(main)) {
         return InteractionHand.MAIN_HAND;
      } else {
         return !(main.getItem() instanceof net.minecraft.world.item.BowItem) && MobLongbow.isUsable(shooter.getOffhandItem()) ? InteractionHand.OFF_HAND : (InteractionHand)original.call(new Object[]{shooter, vanillaBow});
      }
   }

   @ModifyExpressionValue(
      method = {"reassessWeaponGoal()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"
)},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$useBowGoal(boolean original, @Local(index = 1) ItemStack weapon) {
      return original || MobLongbow.isUsable(weapon);
   }

   @ModifyReturnValue(
      method = {"canFireProjectileWeapon"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$allowLongbow(boolean original, ProjectileWeaponItem weapon) {
      return MobLongbow.isLongbow(weapon) || original;
   }

   @WrapOperation(
      method = {"performRangedAttack"},
      at = {@At(
   value = "INVOKE",
   remap = false,
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$useShotHand(LivingEntity shooter, Predicate<Item> vanillaBow, Operation<InteractionHand> original) {
      return MobLongbow.shotHand(shooter, vanillaBow, (xva$0, xva$1) -> (InteractionHand)original.call(new Object[]{xva$0, xva$1}));
   }

   @WrapOperation(
      method = {"getArrow"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getMobArrow(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 1,
      allow = 1
   )
   private AbstractArrow goety_tinker$createArrow(LivingEntity shooter, ItemStack ammo, float power, Operation<AbstractArrow> original) {
      return MobLongbow.createArrow(shooter, ammo, power, (xva$0, xva$1, xva$2) -> (AbstractArrow)original.call(new Object[]{xva$0, xva$1, xva$2}));
   }

   @WrapOperation(
      method = {"performRangedAttack"},
      at = {@At(
   value = "INVOKE",
   remap = false,
   target = "Lnet/minecraft/world/item/BowItem;customArrow(Lnet/minecraft/world/entity/projectile/AbstractArrow;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 1,
      allow = 1
   )
   private AbstractArrow goety_tinker$finishArrow(BowItem vanillaBow, AbstractArrow arrow, Operation<AbstractArrow> original) {
      return MobLongbow.customArrow((AbstractSkeleton)(Object)this, vanillaBow, arrow, (xva$0, xva$1) -> (AbstractArrow)original.call(new Object[]{xva$0, xva$1}));
   }

   @ModifyExpressionValue(
      method = {"performRangedAttack"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/monster/AbstractSkeleton;getArrow(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 1,
      allow = 1
   )
   private AbstractArrow goety_tinker$restoreMaterialArrow(AbstractArrow arrow) {
      return MobLongbow.finishArrow((AbstractSkeleton)(Object)this, arrow);
   }

   @WrapOperation(
      method = {"performRangedAttack"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$shoot(AbstractArrow arrow, double x, double y, double z, float velocity, float inaccuracy, Operation<Void> original) {
      MobLongbow.shoot((AbstractSkeleton)(Object)this, arrow, x, y, z, velocity, inaccuracy, (xva$0, xva$1, xva$2, xva$3, xva$4, xva$5) -> {
         Void var10000 = (Void)original.call(new Object[]{xva$0, xva$1, xva$2, xva$3, xva$4, xva$5});
      });
   }
}
