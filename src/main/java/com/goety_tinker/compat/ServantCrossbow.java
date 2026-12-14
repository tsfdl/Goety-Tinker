package com.goety_tinker.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.CrossbowAttackMob;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableCrossbowItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tools.TinkerTools;

public final class ServantCrossbow {
   private static final ThreadLocal<ServantCrossbow.Loading> LOADING = new ThreadLocal<>();
   private static final ThreadLocal<ServantCrossbow.Attack> ATTACK = new ThreadLocal<>();
   private static final ThreadLocal<ServantCrossbow.Aim> AIM = new ThreadLocal<>();

   private ServantCrossbow() {
   }

   public static boolean supports(LivingEntity shooter) {
      return shooter instanceof net.minecraft.world.entity.monster.CrossbowAttackMob;
   }

   public static boolean isCrossbow(Item item) {
      return item == TinkerTools.crossbow.get() || item == TinkerTools.warPick.get();
   }

   public static boolean isUsable(LivingEntity shooter, ItemStack stack) {
      return supports(shooter) && isCrossbow(stack.getItem()) && !ToolStack.from(stack).isBroken();
   }

   public static InteractionHand chooseHand(LivingEntity shooter, InteractionHand original) {
      return isUsable(shooter, shooter.getMainHandItem()) ? InteractionHand.MAIN_HAND : (isUsable(shooter, shooter.getOffhandItem()) && !(shooter.getMainHandItem().getItem() instanceof CrossbowItem) ? InteractionHand.OFF_HAND : original);
   }

   public static ServantCrossbow.Draw begin(Mob shooter, InteractionHand hand, ItemStack stack) {
      if (!shooter.level().isClientSide && shooter.isUsingItem() && shooter.getUsedItemHand() == hand && shooter.getUseItem() == stack && isUsable(shooter, stack)) {
         ToolStack tool = ToolStack.from(stack);
         int duration = loaded(tool).isEmpty() ? GeneralInteractionModifierHook.startDrawing(tool, shooter, 1.0F) : 1;
         return new ServantCrossbow.Draw(hand, stack, Math.max(1, duration));
      } else {
         return null;
      }
   }

   public static CompoundTag loaded(ToolStack tool) {
      return tool.getPersistentData().getCompound(ModifiableCrossbowItem.KEY_CROSSBOW_AMMO);
   }

   public static boolean hasAmmo(ItemStack stack) {
      return isCrossbow(stack.getItem()) && !loaded(ToolStack.from(stack)).isEmpty();
   }

   public static void finishDraw(Mob shooter, ServantCrossbow.Draw draw, Runnable release) {
      if (draw.currentUse(shooter)) {
         if (isUsable(shooter, draw.stack()) && !hasAmmo(draw.stack())) {
            ServantCrossbow.Loading previous = (ServantCrossbow.Loading)LOADING.get();
            LOADING.set(new ServantCrossbow.Loading(shooter, draw));

            try {
               release.run();
            } finally {
               if (previous == null) {
                  LOADING.remove();
               } else {
                  LOADING.set(previous);
               }

            }
         } else {
            shooter.stopUsingItem();
         }

      }
   }

   public static boolean loading(LivingEntity shooter, ItemStack weapon) {
      Loading load = LOADING.get();
      return load != null && load.shooter() == shooter && load.draw().stack() == weapon
            && shooter.getItemInHand(load.draw().hand()) == weapon && !shooter.level().isClientSide;
   }

   public static boolean deferBrokenLoad(LivingEntity shooter, InteractionHand hand, ItemStack crossbow) {
      ServantCrossbow.Loading loading = (ServantCrossbow.Loading)LOADING.get();
      return loading != null && loading.shooter() == shooter && loading.draw().hand() == hand && loading.draw().stack() == crossbow;
   }

   public static void attack(LivingEntity shooter, LivingEntity target, InteractionHand hand, ItemStack crossbow) {
      ServantCrossbow.Attack previous = (ServantCrossbow.Attack)ATTACK.get();
      ATTACK.set(new ServantCrossbow.Attack(shooter, target, hand, crossbow));

      try {
         fire(shooter);
      } finally {
         if (previous == null) {
            ATTACK.remove();
         } else {
            ATTACK.set(previous);
         }

      }

   }

   private static boolean fire(LivingEntity shooter) {
      ServantCrossbow.Attack attack = (ServantCrossbow.Attack)ATTACK.get();
      if (attack != null && attack.shooter() == shooter) {
         InteractionHand hand = attack.hand();
         ItemStack crossbow = attack.crossbow();
         LivingEntity target = attack.target();
         if (!shooter.level().isClientSide && shooter.getItemInHand(hand) == crossbow && isUsable(shooter, crossbow) && target.isAlive()) {
            ToolStack tool = ToolStack.from(crossbow);
            CompoundTag ammo = loaded(tool);
            if (!ammo.isEmpty()) {
               ServantCrossbow.Aim previous = (ServantCrossbow.Aim)AIM.get();
               ServantCrossbow.Aim aim = new ServantCrossbow.Aim(shooter, target, tool);
               AIM.set(aim);

               try {
                  ModifiableCrossbowItem.fireCrossbow(tool, shooter, false, hand, ammo);
               } finally {
                  if (previous == null) {
                     AIM.remove();
                  } else {
                     AIM.set(previous);
                  }

               }

               ((CrossbowAttackMob)shooter).onCrossbowAttackPerformed();

            }

            return true;
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   // Only the current arrow may inherit launcher stats while the mob computes its own aim.
   public record Shot(Projectile projectile, float velocity, float accuracy) {}
   private static final ThreadLocal<Shot> ACTIVE = new ThreadLocal<>();
   public static Shot current() { return ACTIVE.get(); }
   public static boolean aiming(IToolStackView tool) { return AIM.get() != null && AIM.get().tool() == tool; }
   public static net.minecraft.world.entity.projectile.AbstractArrow harpoon(
         com.Polarice3.Goety.common.entities.ally.undead.skeleton.SunkenSkeletonServant shooter, ItemStack ammo,
         net.minecraft.world.entity.projectile.AbstractArrow reference) {
      var arrow = shooter.getArrow(ammo.copyWithCount(1), 1F);
      // fireCrossbow reads ammo damage before applying tool stats. Native bonuses belong after that step.
      arrow.setBaseDamage(reference.getBaseDamage());
      return arrow;
   }

   public static boolean aim(LivingEntity shooter, IToolStackView tool, Projectile projectile, float spread, float velocity, float accuracy,
                             ItemStack ammo, boolean primary) {
      Aim aim = AIM.get();
      Attack attack = ATTACK.get();
      if (aim == null || aim.shooter() != shooter || aim.tool() != tool || attack == null) return false;
      var harpoon = projectile instanceof com.Polarice3.Goety.common.entities.projectiles.Harpoon h ? h : null;
      if (harpoon != null && shooter instanceof com.Polarice3.Goety.common.entities.ally.undead.skeleton.SunkenSkeletonServant sunken) {
         harpoon.setBaseDamage(harpoon.getBaseDamage() + sunken.getArrowPower() + sunken.getBaseRangeDamage());
         if (ammo.getItem() instanceof slimeknights.tconstruct.library.tools.item.ModifiableArrowItem) {
            ToolStack material = ToolStack.from(ammo);
            velocity *= slimeknights.tconstruct.library.modifiers.hook.build.ConditionalStatModifierHook.getModifiedStat(
                  material, shooter, slimeknights.tconstruct.library.tools.stat.ToolStats.VELOCITY);
            accuracy *= slimeknights.tconstruct.library.tools.helper.ModifierUtil.getInaccuracy(material, shooter);
         }
      }
      Shot previous = ACTIVE.get();
      ACTIVE.set(new Shot(projectile, velocity, accuracy));
      try {
         ((CrossbowAttackMob)shooter).shootCrossbowProjectile(aim.target(), attack.crossbow(), projectile, spread);
         if (harpoon != null) {
            com.goety_tinker.tinkering.MobVolley.applyHarpoonAmmo(shooter, ammo.copyWithCount(1), harpoon, primary);
            harpoon.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
         }
         return true;
      } finally {
         if (previous == null) ACTIVE.remove(); else ACTIVE.set(previous);
      }
   }

   private static record Aim(LivingEntity shooter, LivingEntity target, ToolStack tool) {
   }

   private static record Attack(LivingEntity shooter, LivingEntity target, InteractionHand hand, ItemStack crossbow) {
   }

   public static record Draw(InteractionHand hand, ItemStack stack, int duration) {
      public boolean currentUse(LivingEntity shooter) {
         return shooter.isUsingItem() && shooter.getUsedItemHand() == this.hand && shooter.getUseItem() == this.stack && shooter.getItemInHand(this.hand) == this.stack;
      }
   }

   private static record Loading(LivingEntity shooter, ServantCrossbow.Draw draw) {
   }
}
