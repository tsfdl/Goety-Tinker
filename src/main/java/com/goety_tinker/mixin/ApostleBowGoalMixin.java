package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import com.goety_tinker.compat.ApostleLongbow;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

// Vanilla goal predicates do not recognize Tinker launchers. Keep the existing AI state machine.
@Mixin(
   targets = {"com.Polarice3.Goety.common.entities.boss.Apostle$ApostleBowGoal"},
   remap = false
)
public abstract class ApostleBowGoalMixin {
   @Unique
   private ItemStack goety_tinker$drawnBow = ItemStack.EMPTY;
   @Unique
   private InteractionHand goety_tinker$drawnHand;

   @ModifyReturnValue(
      method = {"lambda$HaveBow$1(Lnet/minecraft/world/item/ItemStack;)Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private static boolean goety_tinker$allowHeldLongbow(boolean original, ItemStack stack) {
      return original || ApostleLongbow.isUsableLongbow(stack);
   }

   @WrapOperation(
      method = {"tick()V", "m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$selectHand(LivingEntity mob, Predicate<Item> unusedPredicate, Operation<InteractionHand> original) {
      Apostle apostle = (Apostle)mob;
      if (ApostleLongbow.isUsableLongbow(apostle.getMainHandItem())) {
         return InteractionHand.MAIN_HAND;
      } else {
         Predicate<Item> bowItem = (item) -> item instanceof BowItem;
         return (InteractionHand)original.call(new Object[]{apostle, bowItem});
      }
   }

   @WrapOperation(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   ordinal = 1,
   target = "Lcom/Polarice3/Goety/common/entities/boss/Apostle;stopUsingItem()V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleCaptureBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$captureBowDev(Apostle apostle, Operation<Void> original) {
      this.goety_tinker$captureBow(apostle, original);
   }

   @WrapOperation(
      method = {"m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   ordinal = 1,
   target = "Lcom/Polarice3/Goety/common/entities/boss/Apostle;m_5810_()V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleCaptureBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$captureBowSrg(Apostle apostle, Operation<Void> original) {
      this.goety_tinker$captureBow(apostle, original);
   }

   @Unique
   private void goety_tinker$captureBow(Apostle apostle, Operation<Void> original) {
      ItemStack bow = apostle.getUseItem();
      InteractionHand hand = apostle.getUsedItemHand();
      this.goety_tinker$drawnBow = ItemStack.EMPTY;
      this.goety_tinker$drawnHand = null;
      original.call(new Object[]{apostle});
      if (ApostleLongbow.isLongbow(bow.getItem()) || bow.getItem() instanceof BowItem) {
         this.goety_tinker$drawnBow = bow;
         this.goety_tinker$drawnHand = hand;
      }

   }

   @WrapOperation(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lcom/Polarice3/Goety/common/entities/boss/Apostle;performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleFireBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$fireBowDev(Apostle apostle, LivingEntity target, float charge, Operation<Void> original) {
      this.goety_tinker$fireBow(apostle, target, charge, original);
   }

   @WrapOperation(
      method = {"m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lcom/Polarice3/Goety/common/entities/boss/Apostle;m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$apostleFireBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$fireBowSrg(Apostle apostle, LivingEntity target, float charge, Operation<Void> original) {
      this.goety_tinker$fireBow(apostle, target, charge, original);
   }

   @Unique
   private void goety_tinker$fireBow(Apostle apostle, LivingEntity target, float charge, Operation<Void> original) {
      ItemStack bow = this.goety_tinker$drawnBow;
      InteractionHand hand = this.goety_tinker$drawnHand;
      this.goety_tinker$drawnBow = ItemStack.EMPTY;
      this.goety_tinker$drawnHand = null;
      if (bow.isEmpty()) {
         original.call(new Object[]{apostle, target, charge});
      } else {
         ApostleLongbow.fireDrawnBow(apostle, target, charge, hand, bow, (victim, power) -> original.call(new Object[]{apostle, victim, power}));
      }

   }
}
