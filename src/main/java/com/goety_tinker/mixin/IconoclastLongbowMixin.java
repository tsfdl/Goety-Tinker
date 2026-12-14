package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.hostile.cultists.Iconoclast;
import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

// This shooter overrides vanilla projectile selection. Scope changes to the active Tinker shot.
@Mixin(
   value = {Iconoclast.class},
   remap = false
)
public abstract class IconoclastLongbowMixin {
   @ModifyReturnValue(
      method = {"canFireProjectileWeapon(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z", "m_5886_(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$allowLongbow(boolean original, ProjectileWeaponItem weapon) {
      return MobLongbow.isLongbow(weapon) || original;
   }

   @WrapOperation(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V", "m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$useShotHand(LivingEntity shooter, Predicate<Item> vanillaBow, Operation<InteractionHand> original) {
      return MobLongbow.shotHand(shooter, vanillaBow, (xva$0, xva$1) -> (InteractionHand)original.call(new Object[]{xva$0, xva$1}));
   }

   @WrapOperation(
      method = {"getArrow(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getMobArrow(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$iconoclastArrow",
      min = 1,
      max = 1
   )
   private AbstractArrow goety_tinker$createArrowDev(LivingEntity shooter, ItemStack ammo, float power, Operation<AbstractArrow> original) {
      return MobLongbow.createArrow(shooter, ammo, power, (xva$0, xva$1, xva$2) -> (AbstractArrow)original.call(new Object[]{xva$0, xva$1, xva$2}));
   }

   @WrapOperation(
      method = {"getArrow(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;m_37300_(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$iconoclastArrow",
      min = 1,
      max = 1
   )
   private AbstractArrow goety_tinker$createArrowSrg(LivingEntity shooter, ItemStack ammo, float power, Operation<AbstractArrow> original) {
      return MobLongbow.createArrow(shooter, ammo, power, (xva$0, xva$1, xva$2) -> (AbstractArrow)original.call(new Object[]{xva$0, xva$1, xva$2}));
   }

   @ModifyReturnValue(
      method = {"getArrow(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private AbstractArrow goety_tinker$finishArrow(AbstractArrow original) {
      return MobLongbow.finishArrow((Iconoclast)(Object)this, original);
   }

   @WrapOperation(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V", "m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/BowItem;customArrow(Lnet/minecraft/world/entity/projectile/AbstractArrow;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 1,
      allow = 1
   )
   private AbstractArrow goety_tinker$keepShotArrow(BowItem vanillaBow, AbstractArrow arrow, Operation<AbstractArrow> original) {
      return MobLongbow.customArrow((Iconoclast)(Object)this, vanillaBow, arrow, (xva$0, xva$1) -> (AbstractArrow)original.call(new Object[]{xva$0, xva$1}));
   }

   @WrapOperation(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$iconoclastShoot",
      min = 1,
      max = 1
   )
   private void goety_tinker$shootDev(AbstractArrow arrow, double x, double y, double z, float velocity, float inaccuracy, Operation<Void> original) {
      MobLongbow.shoot((Iconoclast)(Object)this, arrow, x, y, z, velocity, inaccuracy, (xva$0, xva$1, xva$2, xva$3, xva$4, xva$5) -> {
         Void var10000 = (Void)original.call(new Object[]{xva$0, xva$1, xva$2, xva$3, xva$4, xva$5});
      });
   }

   @WrapOperation(
      method = {"m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;m_6686_(DDDFF)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$iconoclastShoot",
      min = 1,
      max = 1
   )
   private void goety_tinker$shootSrg(AbstractArrow arrow, double x, double y, double z, float velocity, float inaccuracy, Operation<Void> original) {
      MobLongbow.shoot((Iconoclast)(Object)this, arrow, x, y, z, velocity, inaccuracy, (xva$0, xva$1, xva$2, xva$3, xva$4, xva$5) -> {
         Void var10000 = (Void)original.call(new Object[]{xva$0, xva$1, xva$2, xva$3, xva$4, xva$5});
      });
   }
}
