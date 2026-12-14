package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ai.BackawayCrossbowGoal;
import com.goety_tinker.compat.ServantCrossbow;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

// Vanilla goal predicates do not recognize Tinker launchers. Keep the existing AI state machine.
@Mixin(
   value = {BackawayCrossbowGoal.class},
   remap = false
)
public abstract class BackawayCrossbowGoalAmmoMixin {
   @Shadow
   @Final
   private PathfinderMob mob;

   @WrapOperation(
      method = {"tick()V", "m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;isCharged(Lnet/minecraft/world/item/ItemStack;)Z",
   ordinal = 1
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/CrossbowItem;m_40932_(Lnet/minecraft/world/item/ItemStack;)Z",
   ordinal = 1
)},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$hasLoadedAmmo(ItemStack stack, Operation<Boolean> original) {
      return ServantCrossbow.isUsable(this.mob, stack) ? ServantCrossbow.hasAmmo(stack) : original.call(new Object[]{stack});
   }

   @WrapWithCondition(
      method = {"tick()V", "m_8037_()V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;startUsingItem(Lnet/minecraft/world/InteractionHand;)V",
   ordinal = 1
), @At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/PathfinderMob;m_6672_(Lnet/minecraft/world/InteractionHand;)V",
   ordinal = 1
)},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$skipSecondUse(PathfinderMob shooter, InteractionHand hand, @Local(index = 7) ItemStack active) {
      return !ServantCrossbow.supports(shooter) || !ServantCrossbow.isCrossbow(active.getItem());
   }
}
