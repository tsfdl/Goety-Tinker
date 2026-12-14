package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

// Vanilla goal predicates do not recognize Tinker launchers. Keep the existing AI state machine.
@Mixin({RangedBowAttackGoal.class})
public abstract class RangedBowAttackGoalLongbowMixin {
   @Shadow
   @Final
   private Mob mob;
   @Unique
   private ItemStack goety_tinker$shotBow = ItemStack.EMPTY;
   @Unique
   private InteractionHand goety_tinker$shotHand;

   @ModifyReturnValue(
      method = {"isHoldingBow()Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$recognizeLongbow(boolean original) {
      return original || MobLongbow.supports(this.mob) && (MobLongbow.isUsable(this.mob.getMainHandItem()) || MobLongbow.isUsable(this.mob.getOffhandItem()));
   }

   @WrapOperation(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   remap = false,
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$chooseBowHand(LivingEntity shooter, Predicate<Item> vanillaBow, Operation<InteractionHand> original) {
      ItemStack main = shooter.getMainHandItem();
      if (MobLongbow.supports(shooter) && MobLongbow.isUsable(main)) {
         return InteractionHand.MAIN_HAND;
      } else {
         return !(main.getItem() instanceof net.minecraft.world.item.BowItem) && MobLongbow.isUsable(shooter.getOffhandItem()) ? InteractionHand.OFF_HAND : (InteractionHand)original.call(new Object[]{shooter, vanillaBow});
      }
   }

   @Inject(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   shift = Shift.AFTER,
   target = "Lnet/minecraft/world/entity/Mob;startUsingItem(Lnet/minecraft/world/InteractionHand;)V"
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$startDrawing(CallbackInfo ci) {
      ItemStack bow = this.mob.getUseItem();
      if (MobLongbow.supports(this.mob) && MobLongbow.isUsable(bow)) {
         GeneralInteractionModifierHook.startDrawing(ToolStack.from(bow), this.mob, 1.0F);
      }

   }

   @ModifyExpressionValue(
      method = {"tick()V"},
      at = {@At(
   value = "CONSTANT",
   args = {"intValue=20"}
)},
      slice = {@Slice(
   from = @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;getTicksUsingItem()I"
)
)},
      require = 1,
      allow = 1
   )
   private int goety_tinker$longbowDrawTime(int vanillaTicks) {
      ItemStack bow = this.mob.getUseItem();
      if (MobLongbow.supports(this.mob) && MobLongbow.isUsable(bow)) {
         ToolStack tool = ToolStack.from(bow);
         int drawTime = tool.getPersistentData().getInt(GeneralInteractionModifierHook.KEY_DRAWTIME);
         return drawTime > 0 ? drawTime : Math.max(1, GeneralInteractionModifierHook.getDrawtime(tool, this.mob, 1.0F));
      } else {
         return vanillaTicks;
      }
   }

   @WrapOperation(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   ordinal = 1,
   target = "Lnet/minecraft/world/entity/Mob;stopUsingItem()V"
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$captureLongbow(Mob shooter, Operation<Void> original) {
      ItemStack bow = shooter.getUseItem();
      this.goety_tinker$shotBow = ItemStack.EMPTY;
      this.goety_tinker$shotHand = null;
      if (MobLongbow.supports(shooter) && MobLongbow.isLongbow(bow.getItem())) {
         InteractionHand hand = shooter.getUsedItemHand();
         original.call(new Object[]{shooter});
         this.goety_tinker$shotBow = bow;
         this.goety_tinker$shotHand = hand;
      } else {
         original.call(new Object[]{shooter});
      }
   }

   @WrapOperation(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/monster/RangedAttackMob;performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$fireLongbow(RangedAttackMob shooter, LivingEntity target, float power, Operation<Void> original) {
      ItemStack bow = this.goety_tinker$shotBow;
      InteractionHand hand = this.goety_tinker$shotHand;
      this.goety_tinker$shotBow = ItemStack.EMPTY;
      this.goety_tinker$shotHand = null;
      if (bow.isEmpty()) {
         original.call(new Object[]{shooter, target, power});
      } else if (MobLongbow.isUsable(bow) && this.mob.getItemInHand(hand) == bow) {
         MobLongbow.attack(this.mob, (victim, charge) -> original.call(new Object[]{shooter, victim, charge}), target, bow, hand);
      }

   }
}
