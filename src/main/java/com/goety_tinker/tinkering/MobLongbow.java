package com.goety_tinker.tinkering;

import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.build.ConditionalStatModifierHook;
import slimeknights.tconstruct.library.modifiers.hook.ranged.ProjectileLaunchModifierHook;
import slimeknights.tconstruct.library.tools.capability.EntityModifierCapability;
import slimeknights.tconstruct.library.tools.capability.PersistentDataCapability;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.ModDataNBT;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.stat.ToolStats;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.entity.ModifiableArrow;

public final class MobLongbow {
   static final String MOB_ARROW_EFFECTS = "goety_tinker:mob_arrow_effects";
   private static final ThreadLocal<MobLongbow.Shot> CURRENT_SHOT = new ThreadLocal<>();

   private MobLongbow() {
   }

   public static boolean supports(LivingEntity mob) {
      return mob instanceof net.minecraft.world.entity.monster.RangedAttackMob;
   }

   public static boolean isLongbow(Item item) {
      return item == TinkerTools.longbow.get();
   }

   public static boolean isUsable(ItemStack stack) {
      return isLongbow(stack.getItem()) && !ToolStack.from(stack).isBroken();
   }

   public static InteractionHand chooseHand(LivingEntity shooter, Predicate<Item> vanillaBow) {
      ItemStack main = shooter.getMainHandItem();
      if (supports(shooter) && isUsable(main)) {
         return InteractionHand.MAIN_HAND;
      } else {
         return !(main.getItem() instanceof net.minecraft.world.item.BowItem) && isUsable(shooter.getOffhandItem()) ? InteractionHand.OFF_HAND : ProjectileUtil.getWeaponHoldingHand(shooter, vanillaBow);
      }
   }

   public static ItemStack posedLongbow(LivingEntity mob) {
      ItemStack bow = mob.isUsingItem() ? mob.getUseItem() : mob.getItemInHand(bowHand(mob));
      return isUsable(bow) ? bow : ItemStack.EMPTY;
   }

   public static HumanoidArm bowArm(LivingEntity mob) {
      return bowHand(mob) == InteractionHand.MAIN_HAND ? mob.getMainArm() : mob.getMainArm().getOpposite();
   }

   private static InteractionHand bowHand(LivingEntity mob) {
      return mob.isUsingItem() && isUsable(mob.getUseItem()) ? mob.getUsedItemHand() : chooseHand(mob, (item) -> item instanceof BowItem);
   }

   public static InteractionHand shotHand(LivingEntity shooter, Predicate<Item> vanillaBow, BiFunction<LivingEntity, Predicate<Item>, InteractionHand> original) {
      MobLongbow.Shot shot = currentShot(shooter);
      return shot == null ? (InteractionHand)original.apply(shooter, vanillaBow) : shot.hand;
   }

   public static AbstractArrow customArrow(LivingEntity shooter, BowItem vanillaBow, AbstractArrow arrow, BiFunction<BowItem, AbstractArrow, AbstractArrow> original) {
      return currentShot(shooter) == null ? (AbstractArrow)original.apply(vanillaBow, arrow) : arrow;
   }

   public static void attack(LivingEntity shooter, RangedAttackMob attacker, LivingEntity target, ItemStack bow, InteractionHand hand) {
      scoped(shooter, bow, hand, () -> attacker.performRangedAttack(target, 1F));
   }

   public static <T> T nativeFactory(LivingEntity shooter, java.util.function.Supplier<T> factory) {
      Shot shot = currentShot(shooter);
      if (shot == null) return factory.get();
      boolean previous = shot.creating;
      shot.creating = true;
      try { return factory.get(); } finally { shot.creating = previous; }
   }

   public static void scoped(LivingEntity shooter, ItemStack bow, InteractionHand hand, Runnable attack) {
      if (shooter.level().isClientSide || shooter.getItemInHand(hand) != bow || !isUsable(bow)) return;
      Shot previous = CURRENT_SHOT.get();
      CURRENT_SHOT.set(new MobLongbow.Shot(shooter, hand, bow));

      try {
         MobAmmo.attack(shooter, attack);
      } finally {
         if (previous == null) {
            CURRENT_SHOT.remove();
         } else {
            CURRENT_SHOT.set(previous);
         }

      }

   }

   public static boolean acceptsFactory(LivingEntity shooter) {
      Shot shot = currentShot(shooter);
      return shot != null && shot.arrow == null && !shot.creating;
   }

   public static double harpoonBase(LivingEntity shooter, com.Polarice3.Goety.common.entities.projectiles.Harpoon arrow,
                                     ItemStack selected, double original) {
      Shot shot = currentShot(shooter);
      if (!acceptsFactory(shooter) || arrow.getOwner() != shooter || shooter.getItemInHand(shot.hand) != shot.stack) return original;
      shot.arrow = arrow;
      shot.ammo = MobAmmo.draw(shot.bow, shooter, selected);
      if (!ItemStack.isSameItemSameTags(selected, shot.ammo)) {
         // Goety already applied the standard stack. Vanilla appends custom effects unless explicitly cleared.
         if (selected.is(Items.TIPPED_ARROW)) arrow.setEffectsFromItem(new ItemStack(Items.ARROW));
         arrow.setEffectsFromItem(shot.ammo);
      }
      ArrowItem factory = (ArrowItem)shot.ammo.getItem();
      double ammoDamage = factory.createArrow(shooter.level(), shot.ammo.copy(), shooter).getBaseDamage();
      float base = (float)(ammoDamage - 2.0D + shot.bow.getStats().get(ToolStats.PROJECTILE_DAMAGE));
      return ConditionalStatModifierHook.getModifiedStat(shot.bow, shooter, ToolStats.PROJECTILE_DAMAGE, base);
   }

   public static boolean isPending(AbstractArrow arrow) {
      Shot shot = CURRENT_SHOT.get();
      return shot != null && shot.arrow == arrow && !shot.launched;
   }

   public static AbstractArrow createArrow(LivingEntity shooter, ItemStack ammo, float power, MobLongbow.ArrowFactory original) {
      MobLongbow.Shot shot = currentShot(shooter);
      if (shot == null) {
         return original.create(shooter, ammo, power);
      } else {
         shot.ammo = MobAmmo.draw(shot.bow, shooter, ammo);
         ArrowItem factory = (ArrowItem)shot.ammo.getItem();
         shot.creating = true;
         AbstractArrow arrow;
         try {
            arrow = DeathShot.createArrow(factory, shooter.level(), shot.ammo, shooter, shot.bow);
         } finally {
            shot.creating = false;
         }
         shot.arrow = arrow;
         float base = (float)(arrow.getBaseDamage() - 2.0D + shot.bow.getStats().get(ToolStats.PROJECTILE_DAMAGE));
         arrow.setBaseDamage(ConditionalStatModifierHook.getModifiedStat(shot.bow, shooter, ToolStats.PROJECTILE_DAMAGE, base));
         if (!(arrow instanceof ModifiableArrow)) {
            return arrow;
         } else {
            shot.effectsCarrier = new Arrow(shooter.level(), shooter);
            shot.effectsCarrier.setBaseDamage(arrow.getBaseDamage());
            return shot.effectsCarrier;
         }
      }
   }

   public static AbstractArrow finishArrow(LivingEntity shooter, AbstractArrow arrow) {
      MobLongbow.Shot shot = currentShot(shooter);
      if (shot != null && arrow == shot.effectsCarrier) {
         transferEffects(arrow,shot.arrow);
         shot.arrow.setBaseDamage(arrow.getBaseDamage());
         return shot.arrow;
      } else {
         return arrow;
      }
   }

   public static void transferEffects(AbstractArrow carrier, AbstractArrow actual) {
      CompoundTag saved = new CompoundTag();
      carrier.addAdditionalSaveData(saved);
      ListTag effects = saved.getList("CustomPotionEffects",10);
      if (actual instanceof Arrow vanilla) {
         for (int i=0; i<effects.size(); i++) {
            MobEffectInstance effect = MobEffectInstance.load(effects.getCompound(i));
            if (effect != null) vanilla.addEffect(effect);
         }
      } else if (!effects.isEmpty()) actual.getPersistentData().put("goety_tinker:mob_arrow_effects",effects);
   }

   public static void applyMobArrowEffects(AbstractArrow arrow, LivingEntity target) {
      Tag i = arrow.getPersistentData().get("goety_tinker:mob_arrow_effects");
      if (i instanceof ListTag effects) {
         for(int var5 = 0; var5 < effects.size(); ++var5) {
            MobEffectInstance effect = MobEffectInstance.load(effects.getCompound(var5));
            if (effect != null) {
               target.addEffect(effect, arrow.getEffectSource());
            }
         }

      }
   }

   public static void shoot(LivingEntity shooter, AbstractArrow arrow, double x, double y, double z, float vanillaVelocity, float vanillaInaccuracy, MobLongbow.ArrowShooter original) {
      MobLongbow.Shot shot = currentShot(shooter);
      if (shot != null && shot.arrow == arrow && !shot.launched) {
         shot.launched = true;
         ToolStack bow = shot.bow;
         AbstractArrow.Pickup pickup = arrow.pickup;
         float velocity = 3.0F * ConditionalStatModifierHook.getModifiedStat(bow, shooter, ToolStats.VELOCITY);
         float accuracy = ModifierUtil.getInaccuracy(bow, shooter);
         double initialDamage = arrow.getBaseDamage();
         byte initialPierce = arrow.getPierceLevel();
         if (arrow instanceof com.Polarice3.Goety.common.entities.projectiles.Harpoon
               && shot.ammo.getItem() instanceof slimeknights.tconstruct.library.tools.item.ModifiableArrowItem) {
            ToolStack material = ToolStack.from(shot.ammo);
            velocity *= ConditionalStatModifierHook.getModifiedStat(material, shooter, ToolStats.VELOCITY);
            accuracy *= ModifierUtil.getInaccuracy(material, shooter);
         }
         original.shoot(arrow, x, y, z, velocity, accuracy);
         arrow.setCritArrow(true);
         MobVolley.applyHarpoonAmmo(shooter, shot.ammo, arrow, true);
         EntityModifierCapability.getCapability(arrow).addModifiers(bow.getModifiers());
         ModDataNBT data = PersistentDataCapability.getOrWarn(arrow);

         for(ModifierEntry modifier : bow.getModifiers()) {
            ((ProjectileLaunchModifierHook)modifier.getHook(ModifierHooks.PROJECTILE_LAUNCH)).onProjectileLaunch(bow, modifier, shooter, shot.ammo, arrow, arrow, data, true);
         }

         arrow.pickup = pickup;
         int fired = MobVolley.launch(shooter,bow,shot.ammo,arrow,new net.minecraft.world.phys.Vec3(x,y,z),velocity,accuracy,initialDamage,initialPierce);
         if (shooter.getItemInHand(shot.hand) == shot.stack) {
            slimeknights.tconstruct.library.tools.helper.ToolDamageUtil.damageAnimated(bow,fired,shooter,shot.hand);
         }
      } else {
         original.shoot(arrow, x, y, z, vanillaVelocity, vanillaInaccuracy);
      }
   }

   private static MobLongbow.Shot currentShot(LivingEntity shooter) {
      MobLongbow.Shot shot = (MobLongbow.Shot)CURRENT_SHOT.get();
      return shot != null && shot.shooter == shooter ? shot : null;
   }

   @FunctionalInterface
   public interface ArrowFactory {
      AbstractArrow create(LivingEntity var1, ItemStack var2, float var3);
   }

   @FunctionalInterface
   public interface ArrowShooter {
      void shoot(AbstractArrow var1, double var2, double var4, double var6, float var8, float var9);
   }

   private static final class Shot {
      private final LivingEntity shooter;
      private final InteractionHand hand;
      private final ItemStack stack;
      private final ToolStack bow;
      private ItemStack ammo;
      private AbstractArrow arrow;
      private Arrow effectsCarrier;
      private boolean creating, launched;

      private Shot(LivingEntity shooter, InteractionHand hand, ItemStack bow) {
         this.shooter = shooter;
         this.hand = hand;
         this.stack = bow;
         this.bow = ToolStack.from(bow);
      }
   }
}
