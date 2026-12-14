package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ai.BackawayCrossbowGoal;
import com.Polarice3.Goety.common.entities.ai.CreatureCrossbowAttackGoal;
import com.goety_tinker.compat.ServantCrossbow;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Vanilla goal predicates do not recognize Tinker launchers. Keep the existing AI state machine.
@Mixin(
   value = {CreatureCrossbowAttackGoal.class, BackawayCrossbowGoal.class, net.minecraft.world.entity.ai.goal.RangedCrossbowAttackGoal.class, net.minecraft.world.entity.ai.behavior.CrossbowAttack.class},
   remap = false
)
public abstract class ServantCrossbowGoalsMixin {
   @Unique
   private ServantCrossbow.Draw goety_tinker$draw;
   @Unique
   private boolean goety_tinker$blockedDraw;

   @WrapOperation(
      method = {"isHoldingCrossbow()Z", "m_25821_()Z", "checkExtraStartConditions(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;)Z", "m_6114_(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;)Z"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;isHolding(Ljava/util/function/Predicate;)Z"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;m_21093_(Ljava/util/function/Predicate;)Z"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;isHolding(Ljava/util/function/Predicate;)Z"), @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;isHolding(Ljava/util/function/Predicate;)Z"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;m_21093_(Ljava/util/function/Predicate;)Z"), @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;m_21093_(Ljava/util/function/Predicate;)Z"
)},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$holding(@Coerce Mob shooter, Predicate<ItemStack> predicate, Operation<Boolean> original) {
      return original.call(new Object[]{shooter, predicate}) || ServantCrossbow.isUsable(shooter, shooter.getMainHandItem()) || ServantCrossbow.isUsable(shooter, shooter.getOffhandItem());
   }

   @WrapOperation(
      method = {"tick()V", "m_8037_()V", "crossbowAttack(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V", "m_22786_(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 2,
      allow = 2
   )
   private InteractionHand goety_tinker$selectHand(LivingEntity shooter, Predicate<Item> predicate, Operation<InteractionHand> original) {
      return ServantCrossbow.chooseHand(shooter, (InteractionHand)original.call(new Object[]{shooter, predicate}));
   }

   @WrapOperation(
      method = {"tick()V", "m_8037_()V", "crossbowAttack(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V", "m_22786_(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;startUsingItem(Lnet/minecraft/world/InteractionHand;)V",
   ordinal = 0
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;m_6672_(Lnet/minecraft/world/InteractionHand;)V",
   ordinal = 0
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;startUsingItem(Lnet/minecraft/world/InteractionHand;)V",ordinal=0), @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;startUsingItem(Lnet/minecraft/world/InteractionHand;)V",
   ordinal = 0
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;m_6672_(Lnet/minecraft/world/InteractionHand;)V",ordinal=0), @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;m_6672_(Lnet/minecraft/world/InteractionHand;)V",
   ordinal = 0
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$beginDraw(@Coerce Mob shooter, InteractionHand hand, Operation<Void> original) {
      ItemStack crossbow = shooter.getItemInHand(hand);
      original.call(new Object[]{shooter, hand});
      this.goety_tinker$draw = ServantCrossbow.begin(shooter, hand, crossbow);
      this.goety_tinker$blockedDraw = this.goety_tinker$draw == null && ServantCrossbow.isUsable(shooter, crossbow);
   }

   @WrapOperation(
      method = {"tick()V", "m_8037_()V", "crossbowAttack(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V", "m_22786_(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;getChargeDuration(Lnet/minecraft/world/item/ItemStack;)I"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;m_40939_(Lnet/minecraft/world/item/ItemStack;)I"
)},
      require = 1,
      allow = 1
   )
   private int goety_tinker$chargeDuration(ItemStack active, Operation<Integer> original) {
      if (this.goety_tinker$blockedDraw) {
         return Integer.MAX_VALUE;
      } else {
         return this.goety_tinker$draw == null ? original.call(new Object[]{active}) : (active == this.goety_tinker$draw.stack() ? this.goety_tinker$draw.duration() : Integer.MAX_VALUE);
      }
   }

   @WrapOperation(
      method = {"tick()V", "m_8037_()V", "crossbowAttack(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V", "m_22786_(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;releaseUsingItem()V"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;m_21253_()V"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;releaseUsingItem()V"), @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;releaseUsingItem()V"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;m_21253_()V"), @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Monster;m_21253_()V"
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$finishDraw(@Coerce Mob shooter, Operation<Void> original) {
      if (this.goety_tinker$draw == null) {
         original.call(new Object[]{shooter});
      } else {
         ServantCrossbow.finishDraw(shooter, this.goety_tinker$draw, () -> original.call(new Object[]{shooter}));
      }

   }

   @WrapOperation(
      method = {"tick()V", "m_8037_()V", "crossbowAttack(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V", "m_22786_(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/monster/RangedAttackMob;performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/monster/RangedAttackMob;m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$fire(RangedAttackMob attacker, LivingEntity target, float charge, Operation<Void> original, @Share("customCrossbow") LocalBooleanRef customCrossbow) {
      this.goety_tinker$draw = null;
      this.goety_tinker$blockedDraw = false;
      LivingEntity shooter = (LivingEntity)attacker;
      InteractionHand vanilla = shooter.getMainHandItem().getItem() instanceof CrossbowItem ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
      InteractionHand hand = ServantCrossbow.chooseHand(shooter, vanilla);
      ItemStack crossbow = shooter.getItemInHand(hand);
      if (ServantCrossbow.isUsable(shooter, crossbow)) {
         customCrossbow.set(true);
         // Interface injection is unavailable on Mixin 0.8.5. Delegate aim via the mob callback.
         ServantCrossbow.attack(shooter, target, hand, crossbow);
      } else {
         original.call(new Object[]{attacker, target, charge});
      }

   }

   @WrapWithCondition(
      method = {"tick()V", "m_8037_()V", "crossbowAttack(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V", "m_22786_(Lnet/minecraft/world/entity/Mob;Lnet/minecraft/world/entity/LivingEntity;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;setCharged(Lnet/minecraft/world/item/ItemStack;Z)V"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;m_40884_(Lnet/minecraft/world/item/ItemStack;Z)V"
)},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$clearVanillaCharge(ItemStack crossbow, boolean charged, @Share("customCrossbow") LocalBooleanRef customCrossbow) {
      return !customCrossbow.get();
   }

   @WrapWithCondition(
      method = {"stop()V", "m_8041_()V", "stop(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;J)V", "m_6732_(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;J)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;setCharged(Lnet/minecraft/world/item/ItemStack;Z)V"
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;m_40884_(Lnet/minecraft/world/item/ItemStack;Z)V"
)},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$stopVanillaCharge(ItemStack crossbow, boolean charged) {
      return this.goety_tinker$draw == null;
   }

   @Inject(
      method = {"stop()V", "m_8041_()V", "stop(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;J)V", "m_6732_(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Mob;J)V"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private void goety_tinker$forgetDraw(CallbackInfo ci) {
      this.goety_tinker$draw = null;
      this.goety_tinker$blockedDraw = false;
   }
}
