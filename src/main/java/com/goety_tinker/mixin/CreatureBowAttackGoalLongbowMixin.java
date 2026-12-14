package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ai.CreatureBowAttackGoal;
import com.goety_tinker.compat.ServantLongbow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.RangedAttackMob;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

// Vanilla goal predicates do not recognize Tinker launchers. Keep the existing AI state machine.
@Mixin(
   value = {CreatureBowAttackGoal.class},
   remap = false
)
public abstract class CreatureBowAttackGoalLongbowMixin {
   @Shadow
   @Final
   private Mob mob;

   @ModifyReturnValue(
      method = {"isHoldingBow()Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$holdingLongbow(boolean original) {
      return original || ServantLongbow.isUsable(this.mob, this.mob.getMainHandItem()) || ServantLongbow.isUsable(this.mob, this.mob.getOffhandItem());
   }

   @ModifyExpressionValue(
      method = {"tick()V", "m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$drawLongbow(InteractionHand original) {
      return ServantLongbow.chooseHand(this.mob, original);
   }

   @WrapOperation(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;stopUsingItem()V",
   ordinal = 1
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$captureServantBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$captureDev(Mob shooter, Operation<Void> original, @Share("drawnBow") LocalRef<ServantLongbow.Draw> draw) {
      draw.set(ServantLongbow.capture(shooter));
      original.call(new Object[]{shooter});
   }

   @WrapOperation(
      method = {"m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/Mob;m_5810_()V",
   ordinal = 1
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$captureServantBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$captureSrg(Mob shooter, Operation<Void> original, @Share("drawnBow") LocalRef<ServantLongbow.Draw> draw) {
      draw.set(ServantLongbow.capture(shooter));
      original.call(new Object[]{shooter});
   }

   @WrapOperation(
      method = {"tick()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/monster/RangedAttackMob;performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$fireServantBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$attackDev(RangedAttackMob shooter, LivingEntity target, float charge, Operation<Void> original, @Share("drawnBow") LocalRef<ServantLongbow.Draw> draw) {
      this.goety_tinker$attack(shooter, target, charge, original, (ServantLongbow.Draw)draw.get());
   }

   @WrapOperation(
      method = {"m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/monster/RangedAttackMob;m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$fireServantBow",
      min = 1,
      max = 1
   )
   private void goety_tinker$attackSrg(RangedAttackMob shooter, LivingEntity target, float charge, Operation<Void> original, @Share("drawnBow") LocalRef<ServantLongbow.Draw> draw) {
      this.goety_tinker$attack(shooter, target, charge, original, (ServantLongbow.Draw)draw.get());
   }

   @Unique
   private void goety_tinker$attack(RangedAttackMob shooter, LivingEntity target, float charge, Operation<Void> original, ServantLongbow.Draw draw) {
      if (draw == null) {
         original.call(new Object[]{shooter, target, charge});
      } else {
         ServantLongbow.fire(this.mob, draw, () -> original.call(new Object[]{shooter, target, charge}));
      }

   }

   // Goety hardcodes twenty ticks after checking sight. Only adjust the active draw.
   @ModifyExpressionValue(method={"tick","m_8037_"},at={@At(value="INVOKE",target="Lnet/minecraft/world/entity/Mob;getTicksUsingItem()I"),
         @At(value="INVOKE",target="Lnet/minecraft/world/entity/Mob;m_21252_()I")},require=1,allow=1)
   private int goety_tinker$progress(int elapsed) {
      var bow = mob.getUseItem();
      if (!ServantLongbow.isUsable(mob,bow)) return elapsed;
      int duration = slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook.getDrawtime(
          slimeknights.tconstruct.library.tools.nbt.ToolStack.from(bow),mob,1F);
      return elapsed >= Math.max(1,duration) ? 20 : 0;
   }
}
