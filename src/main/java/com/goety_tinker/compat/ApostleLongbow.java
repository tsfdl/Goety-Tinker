package com.goety_tinker.compat;

import com.Polarice3.Goety.common.entities.boss.Apostle;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import slimeknights.tconstruct.common.TinkerTags.Items;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ConditionalStatModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.tools.capability.EntityModifierCapability;
import slimeknights.tconstruct.library.tools.capability.PersistentDataCapability;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tools.TinkerTools;

public final class ApostleLongbow {
   private static final ThreadLocal<ApostleLongbow.DrawnBow> DRAWN_BOW = new ThreadLocal<>();

   private ApostleLongbow() {
   }

   public static boolean isLongbow(Item item) {
      return item == TinkerTools.longbow.get();
   }

   public static boolean isUsableLongbow(ItemStack stack) {
      return isLongbow(stack.getItem()) && !ToolStack.from(stack).isBroken();
   }

   public static ItemStack getSelectedLongbow(Apostle apostle) {
      ItemStack weapon = apostle.getItemInHand(bowHand(apostle));
      return isUsableLongbow(weapon) ? weapon : ItemStack.EMPTY;
   }

   public static ItemStack firingLongbow(Apostle apostle) {
      ApostleLongbow.DrawnBow shot = (ApostleLongbow.DrawnBow)DRAWN_BOW.get();
      ItemStack weapon = shot != null && shot.apostle() == apostle ? shot.stack() : apostle.getItemInHand(selectHand(apostle));
      return isUsableLongbow(weapon) ? weapon : ItemStack.EMPTY;
   }

   public static HumanoidArm bowArm(Apostle apostle) {
      return bowHand(apostle) == InteractionHand.MAIN_HAND ? apostle.getMainArm() : apostle.getMainArm().getOpposite();
   }

   private static InteractionHand bowHand(Apostle apostle) {
      ItemStack active = apostle.getUseItem();
      return !apostle.isUsingItem() || !(active.getItem() instanceof BowItem) && !isUsableLongbow(active) ? selectHand(apostle) : apostle.getUsedItemHand();
   }

   public static InteractionHand selectHand(Apostle apostle) {
      return selectHand(apostle, ProjectileUtil::getWeaponHoldingHand);
   }

   private static InteractionHand selectHand(Apostle apostle, BiFunction<LivingEntity, Predicate<Item>, InteractionHand> selector) {
      return isUsableLongbow(apostle.getMainHandItem()) ? InteractionHand.MAIN_HAND : (InteractionHand)selector.apply(apostle, (Predicate)(item) -> item instanceof BowItem);
   }

   public static InteractionHand firingHand(Apostle apostle, BiFunction<LivingEntity, Predicate<Item>, InteractionHand> original) {
      ApostleLongbow.DrawnBow shot = (ApostleLongbow.DrawnBow)DRAWN_BOW.get();
      return shot != null && shot.apostle() == apostle ? shot.hand() : selectHand(apostle, original);
   }

   public static void fireDrawnBow(Apostle apostle, LivingEntity target, float charge, InteractionHand hand, ItemStack bow, BiConsumer<LivingEntity, Float> original) {
      if ((bow.getItem() instanceof BowItem || isUsableLongbow(bow)) && apostle.getItemInHand(hand) == bow) {
         ApostleLongbow.DrawnBow previous = (ApostleLongbow.DrawnBow)DRAWN_BOW.get();
         DRAWN_BOW.set(new ApostleLongbow.DrawnBow(apostle, hand, bow));

         try {
            com.goety_tinker.tinkering.MobAmmo.attack(apostle, () -> original.accept(target, charge));
         } finally {
            if (previous == null) {
               DRAWN_BOW.remove();
            } else {
               DRAWN_BOW.set(previous);
            }

         }

      }
   }

   public static ItemStack getAmmo(Apostle apostle, ProjectileWeaponItem bow) {
      Predicate<ItemStack> supported = bow.getSupportedHeldProjectiles();
      ItemStack ammo = ProjectileWeaponItem.getHeldProjectile(apostle, (stack) -> stack.getItem() instanceof ArrowItem && !stack.is(Items.BALLISTA_AMMO) && supported.test(stack));
      ItemStack standard = ammo.isEmpty() ? new ItemStack(net.minecraft.world.item.Items.ARROW) : ammo;
      DrawnBow draw = DRAWN_BOW.get();
      if (draw == null || draw.apostle() != apostle || draw.stack().getItem() != bow || apostle.level().isClientSide) return standard.copyWithCount(1);
      return com.goety_tinker.tinkering.MobAmmo.draw(ToolStack.from(draw.stack()), apostle, standard);
   }

   public static float getLaunchVelocity(ToolStack tool, Apostle apostle) {
      return ConditionalStatModifierHook.getModifiedStat(tool, apostle, ToolStats.VELOCITY) * 3.0F;
   }

   public static void applyLaunchModifiers(Apostle apostle, ItemStack bow, ItemStack ammo, AbstractArrow deathArrow) {
      ToolStack tool = ToolStack.from(bow);
      AbstractArrow reference = ((ArrowItem)ammo.getItem()).createArrow(apostle.level(), ammo.copy(), apostle);
      float baseDamage = (float)(reference.getBaseDamage() - 2.0D + (double)((Float)tool.getStats().get(ToolStats.PROJECTILE_DAMAGE)).floatValue());
      deathArrow.setBaseDamage((double)ConditionalStatModifierHook.getModifiedStat(tool, apostle, ToolStats.PROJECTILE_DAMAGE, baseDamage) * com.Polarice3.Goety.config.AttributesConfig.ApostleBowDamage.get());
      AbstractArrow.Pickup pickup = deathArrow.pickup;
      ModifierNBT modifiers = tool.getModifiers();
      EntityModifierCapability.getCapability(deathArrow).addModifiers(modifiers);
      ModDataNBT projectileData = PersistentDataCapability.getOrWarn(deathArrow);

      for(ModifierEntry modifier : modifiers) {
         ((ProjectileLaunchModifierHook)modifier.getHook(ModifierHooks.PROJECTILE_LAUNCH)).onProjectileLaunch(tool, modifier, apostle, ammo, deathArrow, deathArrow, projectileData, true);
      }

      deathArrow.pickup = pickup;
      int fired = com.goety_tinker.tinkering.MobVolley.launch(apostle,tool,ammo,deathArrow,deathArrow.getDeltaMovement(),getLaunchVelocity(tool,apostle),slimeknights.tconstruct.library.tools.helper.ModifierUtil.getInaccuracy(tool,apostle));
      var draw = DRAWN_BOW.get();
      if (draw != null && draw.apostle() == apostle && apostle.getItemInHand(draw.hand()) == bow) {
         slimeknights.tconstruct.library.tools.helper.ToolDamageUtil.damageAnimated(tool,fired,apostle,draw.hand());
      }
   }

   private static record DrawnBow(Apostle apostle, InteractionHand hand, ItemStack stack) {
   }
}
