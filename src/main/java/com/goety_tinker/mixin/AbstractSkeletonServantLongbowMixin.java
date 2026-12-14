package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.undead.skeleton.AbstractSkeletonServant;
import com.goety_tinker.compat.ServantCrossbow;
import com.goety_tinker.compat.ServantLongbow;
import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

// This shooter overrides vanilla projectile selection. Scope changes to the active Tinker shot.
@Mixin(
   value = {AbstractSkeletonServant.class},
   remap = false
)
public abstract class AbstractSkeletonServantLongbowMixin {
   @Unique
   private static final String DEV = "performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V";
   @Unique
   private static final String SRG = "m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V";

   @ModifyExpressionValue(
      method = {"reassessWeaponGoal()V"},
      at = {@At("MIXINEXTRAS:EXPRESSION")},
      require = 2,
      allow = 2
   )
   @Definition(
      id = "Bow",
      type = {BowItem.class}
   )
   @Expression({"? instanceof Bow"})
   private boolean goety_tinker$chooseBowGoal(boolean original) {
      LivingEntity shooter = (LivingEntity)(Object)this;
      return original || ServantLongbow.isUsable(shooter, shooter.getMainHandItem()) || ServantLongbow.isUsable(shooter, shooter.getOffhandItem());
   }

   @ModifyExpressionValue(
      method = {"mobInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", "m_6071_(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"},
      at = {@At("MIXINEXTRAS:EXPRESSION")},
      require = 1,
      allow = 1
   )
   @Definition(
      id = "Bow",
      type = {BowItem.class}
   )
   @Expression({"? instanceof Bow"})
   private boolean goety_tinker$offerLongbow(boolean original, Player player, InteractionHand hand) {
      return original || ServantLongbow.isUsable((LivingEntity)(Object)this, player.getItemInHand(hand));
   }

   @ModifyExpressionValue(
      method = {"mobInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;", "m_6071_(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"},
      at = {@At("MIXINEXTRAS:EXPRESSION")},
      require = 1,
      allow = 1
   )
   @Definition(
      id = "Crossbow",
      type = {CrossbowItem.class}
   )
   @Expression({"? instanceof Crossbow"})
   private boolean goety_tinker$offerCrossbow(boolean original, Player player, InteractionHand hand) {
      return original || ServantCrossbow.isUsable((LivingEntity)(Object)this, player.getItemInHand(hand));
   }

   @ModifyReturnValue(
      method = {"canFireProjectileWeapon(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z", "m_5886_(Lnet/minecraft/world/item/ProjectileWeaponItem;)Z"},
      at = {@At("RETURN")},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$canFireLongbow(boolean original, ProjectileWeaponItem item) {
      return original || ServantLongbow.supports((LivingEntity)(Object)this) && MobLongbow.isLongbow(item);
   }

   @ModifyExpressionValue(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V", "m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"
)},
      require = 1,
      allow = 1
   )
   private InteractionHand goety_tinker$firingHand(InteractionHand original) {
      ServantLongbow.Shot shot = this.goety_tinker$shot();
      return shot == null ? original : shot.hand();
   }

   @WrapOperation(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V", "m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lcom/Polarice3/Goety/common/entities/ally/undead/skeleton/AbstractSkeletonServant;getMobArrow(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 1,
      allow = 1
   )
   private AbstractArrow goety_tinker$nativeArrow(AbstractSkeletonServant shooter, ItemStack ammo, float charge, Operation<AbstractArrow> original) {
      ServantLongbow.Shot shot = ServantLongbow.firing(shooter);
      AbstractArrow arrow = shot == null ? original.call(shooter,ammo,charge) : MobLongbow.nativeFactory(shooter, () -> original.call(shooter,shot.nativeAmmo(ammo),charge));
      if (shot != null) {
         return shot.prepareArrow(arrow);
      }

      return arrow;
   }

   @ModifyExpressionValue(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V", "m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At("MIXINEXTRAS:EXPRESSION")},
      require = 1,
      allow = 1
   )
   @Definition(
      id = "Bow",
      type = {BowItem.class}
   )
   @Expression({"? instanceof Bow"})
   private boolean goety_tinker$skipOtherBow(boolean original) {
      return original && this.goety_tinker$shot() == null;
   }

   @WrapOperation(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;shoot(DDDFF)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$servantBowShoot",
      min = 1,
      max = 1
   )
   private void goety_tinker$shootDev(AbstractArrow arrow, double x, double y, double z, float speed, float accuracy, Operation<Void> original) {
      this.goety_tinker$shoot(arrow, x, y, z, speed, accuracy, original);
   }

   @WrapOperation(
      method = {"m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/entity/projectile/AbstractArrow;m_6686_(DDDFF)V"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$servantBowShoot",
      min = 1,
      max = 1
   )
   private void goety_tinker$shootSrg(AbstractArrow arrow, double x, double y, double z, float speed, float accuracy, Operation<Void> original) {
      this.goety_tinker$shoot(arrow, x, y, z, speed, accuracy, original);
   }

   @Unique
   private void goety_tinker$shoot(AbstractArrow arrow, double x, double y, double z, float speed, float accuracy, Operation<Void> original) {
      ServantLongbow.Shot shot = this.goety_tinker$shot();
      original.call(new Object[]{arrow, x, y, z, shot == null ? speed : shot.velocity(arrow), shot == null ? accuracy : shot.inaccuracy(arrow)});
      if (shot != null) {
         shot.launch(arrow);
      }

   }

   @ModifyExpressionValue(
      method = {"performRangedAttack(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$servantBowDamage",
      min = 1,
      max = 1
   )
   private boolean goety_tinker$damageDev(boolean spawned) {
      return this.goety_tinker$damage(spawned);
   }

   @ModifyExpressionValue(
      method = {"m_6504_(Lnet/minecraft/world/entity/LivingEntity;F)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/level/Level;m_7967_(Lnet/minecraft/world/entity/Entity;)Z"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$servantBowDamage",
      min = 1,
      max = 1
   )
   private boolean goety_tinker$damageSrg(boolean spawned) {
      return this.goety_tinker$damage(spawned);
   }

   @Unique
   private boolean goety_tinker$damage(boolean spawned) {
      ServantLongbow.Shot shot = this.goety_tinker$shot();
      if (spawned && shot != null) {
         shot.damageBow();
      }

      return spawned;
   }

   @Unique
   private ServantLongbow.Shot goety_tinker$shot() {
      return ServantLongbow.firing((LivingEntity)(Object)this);
   }
}
