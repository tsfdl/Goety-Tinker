package com.goety_tinker.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.Polarice3.Goety.common.entities.hostile.cultists.Cultist;
import com.Polarice3.Goety.common.entities.hostile.cultists.Cultist.CultistArmPose;
import com.goety_tinker.compat.ApostleLongbow;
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
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.LocalCapture;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

// This shooter overrides vanilla projectile selection. Scope changes to the active Tinker shot.
@Mixin(
   value = {Apostle.class},
   remap = false
)
public abstract class ApostleLongbowMixin {
   @WrapOperation(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V", "m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$useFiringHand(LivingEntity shooter, Predicate<Item> vanillaBow, Operation<InteractionHand> original) {
      return ApostleLongbow.firingHand((Apostle)shooter, (xva$0, xva$1) -> (InteractionHand)original.call(new Object[]{xva$0, xva$1}));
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
   private AbstractArrow goety_tinker$keepDeathArrow(BowItem vanillaBow, AbstractArrow arrow, Operation<AbstractArrow> original) {
      return ApostleLongbow.firingLongbow((Apostle)(Object)this).isEmpty() ? (AbstractArrow)original.call(new Object[]{vanillaBow, arrow}) : arrow;
   }

   @ModifyReturnValue(
      method = {"canFireProjectileWeapon(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z", "m_5886_(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$allowLongbow(boolean original, ProjectileWeaponItem weapon) {
      return original || ApostleLongbow.isLongbow(weapon);
   }

   @Inject(
      method = {"getProjectile(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;", "m_6298_(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 1,
      allow = 1
   )
   private void goety_tinker$selectLongbowAmmo(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
      if (ApostleLongbow.isLongbow(weapon.getItem())) {
         cir.setReturnValue(ApostleLongbow.getAmmo((Apostle)(Object)this, (ProjectileWeaponItem)weapon.getItem()));
      }

   }

   @ModifyReturnValue(
      method = {"getArmPose"},
      at = {@At("TAIL")},
      require = 1,
      allow = 1
   )
   private Cultist.CultistArmPose goety_tinker$longbowArmPose(Cultist.CultistArmPose original) {
      Apostle apostle = (Apostle)(Object)this;
      if (original == CultistArmPose.CROSSED && !ApostleLongbow.getSelectedLongbow(apostle).isEmpty()) {
         if (apostle.isSpellcasting() || apostle.isSettingUpSecond()) {
            return CultistArmPose.SPELL_AND_WEAPON;
         }

         if (apostle.isAggressive()) {
            return CultistArmPose.BOW_AND_ARROW;
         }
      }

      return original;
   }

   @ModifyArg(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"
),
      index = 3,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleLongbowVelocity",
      min = 1,
      max = 1
   )
   private float goety_tinker$velocityDev(float original) {
      return this.goety_tinker$longbowVelocity(original);
   }

   @ModifyArg(
      method = {"m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;m_6686_(DDDFF)V"
),
      index = 3,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleLongbowVelocity",
      min = 1,
      max = 1
   )
   private float goety_tinker$velocitySrg(float original) {
      return this.goety_tinker$longbowVelocity(original);
   }

   @ModifyArg(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"
),
      index = 4,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleLongbowInaccuracy",
      min = 1,
      max = 1
   )
   private float goety_tinker$inaccuracyDev(float original) {
      return this.goety_tinker$longbowInaccuracy(original);
   }

   @ModifyArg(
      method = {"m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;m_6686_(DDDFF)V"
),
      index = 4,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleLongbowInaccuracy",
      min = 1,
      max = 1
   )
   private float goety_tinker$inaccuracySrg(float original) {
      return this.goety_tinker$longbowInaccuracy(original);
   }

   @Unique
   private float goety_tinker$longbowVelocity(float original) {
      Apostle apostle = (Apostle)(Object)this;
      ItemStack bow = ApostleLongbow.firingLongbow(apostle);
      return bow.isEmpty() ? original : ApostleLongbow.getLaunchVelocity(ToolStack.from(bow), apostle);
   }

   @Unique
   private float goety_tinker$longbowInaccuracy(float original) {
      Apostle apostle = (Apostle)(Object)this;
      ItemStack bow = ApostleLongbow.firingLongbow(apostle);
      return bow.isEmpty() ? original : ModifierUtil.getInaccuracy(ToolStack.from(bow), apostle);
   }

   @Inject(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V",
   shift = Shift.AFTER
)},
      locals = LocalCapture.CAPTURE_FAILHARD,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleLongbowPayload",
      min = 1,
      max = 1
   )
   private void goety_tinker$payloadDev(LivingEntity target, float charge, CallbackInfo ci, ItemStack ammo, AbstractArrow arrow) {
      this.goety_tinker$longbowPayload(ammo, arrow);
   }

   @Inject(
      method = {"m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;m_6686_(DDDFF)V",
   shift = Shift.AFTER
)},
      locals = LocalCapture.CAPTURE_FAILHARD,
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleLongbowPayload",
      min = 1,
      max = 1
   )
   private void goety_tinker$payloadSrg(LivingEntity target, float charge, CallbackInfo ci, ItemStack ammo, AbstractArrow arrow) {
      this.goety_tinker$longbowPayload(ammo, arrow);
   }

   @Unique
   private void goety_tinker$longbowPayload(ItemStack ammo, AbstractArrow arrow) {
      Apostle apostle = (Apostle)(Object)this;
      ItemStack bow = ApostleLongbow.firingLongbow(apostle);
      if (!bow.isEmpty()) {
         ApostleLongbow.applyLaunchModifiers(apostle, bow, ammo, arrow);
      }

   }

   // Bind material stats before shooting, without replacing the Apostle's own DeathArrow.
   @ModifyExpressionValue(method={"performRangedAttack","m_6504_"},at=@At(value="INVOKE",target="Lcom/Polarice3/Goety/common/entities/boss/Apostle;getArrow(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"),require=1)
   private AbstractArrow goety_tinker$bind(AbstractArrow arrow, @com.llamalad7.mixinextras.sugar.Local ItemStack ammo) {
      Apostle owner = (Apostle)(Object)this;
      if (!ApostleLongbow.firingLongbow(owner).isEmpty() && arrow instanceof com.goety_tinker.tinkering.DeathArrowAmmo data) {
         if (ammo.is(net.minecraft.world.item.Items.SPECTRAL_ARROW)) {
            data.goety_tinker$markSpectral();
         } else if (ammo.getItem() instanceof slimeknights.tconstruct.library.tools.item.ModifiableArrowItem) {
            data.goety_tinker$bindAmmo(ammo, owner);
         }
      }
      return arrow;
   }
}
