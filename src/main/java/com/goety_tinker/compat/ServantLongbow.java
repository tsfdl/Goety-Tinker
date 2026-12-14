package com.goety_tinker.compat;

import com.goety_tinker.tinkering.MobLongbow;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ConditionalStatModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.tools.capability.EntityModifierCapability;
import slimeknights.tconstruct.library.tools.capability.PersistentDataCapability;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import slimeknights.tconstruct.library.tools.item.ModifiableArrowItem;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ModifierNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

public final class ServantLongbow {
   private static final ThreadLocal<ServantLongbow.Shot> FIRING = new ThreadLocal<>();

   private ServantLongbow() {
   }

   public static boolean supports(LivingEntity shooter) {
      return shooter instanceof net.minecraft.world.entity.monster.RangedAttackMob;
   }

   public static boolean isUsable(LivingEntity shooter, ItemStack stack) {
      return supports(shooter) && MobLongbow.isUsable(stack);
   }

   public static InteractionHand chooseHand(LivingEntity shooter, InteractionHand original) {
      ItemStack main = shooter.getMainHandItem();
      if (isUsable(shooter, main)) {
         return InteractionHand.MAIN_HAND;
      } else {
         return !(main.getItem() instanceof BowItem) && isUsable(shooter, shooter.getOffhandItem()) ? InteractionHand.OFF_HAND : original;
      }
   }

   public static ServantLongbow.Draw capture(LivingEntity shooter) {
      ItemStack stack = shooter.getUseItem();
      return supports(shooter) && MobLongbow.isLongbow(stack.getItem()) ? new ServantLongbow.Draw(shooter.getUsedItemHand(), stack) : null;
   }

   public static void fire(LivingEntity shooter, ServantLongbow.Draw draw, Runnable original) {
      if (!shooter.level().isClientSide && shooter.getItemInHand(draw.hand()) == draw.stack() && isUsable(shooter, draw.stack())) {
         ServantLongbow.Shot previous = (ServantLongbow.Shot)FIRING.get();
         FIRING.set(new ServantLongbow.Shot(shooter, draw, ToolStack.from(draw.stack())));

         try {
            MobLongbow.scoped(shooter, draw.stack(), draw.hand(), original);
         } finally {
            if (previous == null) {
               FIRING.remove();
            } else {
               FIRING.set(previous);
            }

         }

      }
   }

   public static ServantLongbow.Shot firing(LivingEntity shooter) {
      ServantLongbow.Shot shot = (ServantLongbow.Shot)FIRING.get();
      return shot != null && shot.shooter == shooter ? shot : null;
   }

   public static record Draw(InteractionHand hand, ItemStack stack) {
   }

   public static final class Shot {
      private final LivingEntity shooter;
      private final ServantLongbow.Draw draw;
      private final ToolStack tool;
      private ItemStack ammo;
      private GhostArrowMaterialAmmo materialArrow;
      private double materialFactoryDamage;

      private Shot(LivingEntity shooter, ServantLongbow.Draw draw, ToolStack tool) {
         this.shooter = shooter;
         this.draw = draw;
         this.tool = tool;
      }

      public InteractionHand hand() {
         return this.draw.hand();
      }

      public ItemStack nativeAmmo(ItemStack original) {
         this.ammo = com.goety_tinker.tinkering.MobAmmo.draw(tool, shooter, original);
         return ammo.getItem() instanceof ModifiableArrowItem ? new ItemStack(Items.ARROW) : ammo.copyWithCount(1);
      }

      public AbstractArrow prepareArrow(AbstractArrow arrow) {
         if (ammo.getItem() instanceof ModifiableArrowItem && arrow instanceof GhostArrowMaterialAmmo ghost) {
            this.materialArrow = ghost;
            ghost.goety_tinker$bindMaterialAmmo(this.ammo, this.shooter);
            this.materialFactoryDamage = arrow.getBaseDamage();
         } else {
            if (arrow.getClass() == net.minecraft.world.entity.projectile.Arrow.class && ammo.getItem() instanceof ArrowItem factory) {
               var carrier = arrow;
               arrow = com.goety_tinker.tinkering.DeathShot.createArrow(factory, shooter.level(), ammo, shooter, tool);
               MobLongbow.transferEffects(carrier,arrow);
            }
            this.applyDamage(arrow, 0.0D);
         }
         return arrow;
      }

      private void applyDamage(AbstractArrow arrow, double nativeRangeBonus) {
         float base = (float)(arrow.getBaseDamage() - nativeRangeBonus - 2.0D + (double)((Float)this.tool.getStats().get(ToolStats.PROJECTILE_DAMAGE)).floatValue());
         arrow.setBaseDamage((double)ConditionalStatModifierHook.getModifiedStat(this.tool, this.shooter, ToolStats.PROJECTILE_DAMAGE, base) + nativeRangeBonus);
      }

      public float velocity(AbstractArrow arrow) {
         float velocity = 3.0F * ConditionalStatModifierHook.getModifiedStat(this.tool, this.shooter, ToolStats.VELOCITY);
         return this.isBoundArrow(arrow) ? velocity * this.materialArrow.goety_tinker$materialVelocity(this.shooter) : velocity;
      }

      public float inaccuracy(AbstractArrow arrow) {
         float inaccuracy = ModifierUtil.getInaccuracy(this.tool, this.shooter);
         return this.isBoundArrow(arrow) ? inaccuracy * this.materialArrow.goety_tinker$materialInaccuracy(this.shooter) : inaccuracy;
      }

      private boolean isBoundArrow(AbstractArrow arrow) {
         return this.materialArrow != null && this.materialArrow == arrow;
      }

      private int fired = 1;
      public void launch(AbstractArrow arrow) {
         if (this.isBoundArrow(arrow)) {
            double nativeRangeBonus = arrow.getBaseDamage() - this.materialFactoryDamage;
            this.materialArrow.goety_tinker$launchMaterialAmmo(this.shooter, () -> {
               this.applyDamage(arrow, nativeRangeBonus);
               this.launchWeapon(arrow);
            });
         } else {
            this.launchWeapon(arrow);
         }

      }

      private void launchWeapon(AbstractArrow arrow) {
         arrow.setCritArrow(true);
         AbstractArrow.Pickup pickup = arrow.pickup;
         ModifierNBT modifiers = this.tool.getModifiers();
         EntityModifierCapability.getCapability(arrow).addModifiers(modifiers);
         ModDataNBT data = PersistentDataCapability.getOrWarn(arrow);

         for(ModifierEntry modifier : modifiers) {
            ((ProjectileLaunchModifierHook)modifier.getHook(ModifierHooks.PROJECTILE_LAUNCH)).onProjectileLaunch(this.tool, modifier, this.shooter, this.ammo, arrow, arrow, data, true);
         }

         arrow.pickup = pickup;
         fired = com.goety_tinker.tinkering.MobVolley.launch(shooter,tool,ammo,arrow,arrow.getDeltaMovement(),velocity(arrow),inaccuracy(arrow));
      }

      public void damageBow() {
         if (this.shooter.getItemInHand(this.draw.hand()) == this.draw.stack()) {
            ToolDamageUtil.damageAnimated(this.tool, fired, this.shooter, this.draw.hand());
         }

      }
   }
}
