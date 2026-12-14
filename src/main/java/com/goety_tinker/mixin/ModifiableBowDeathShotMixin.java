package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.DeathShot;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableBowItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

// Arrow factories and entity persistence have no shared material-ammo hook. Preserve the original projectile.
@Mixin(
   value = {ModifiableBowItem.class},
   remap = false
)
public abstract class ModifiableBowDeathShotMixin {
   @WrapOperation(
      method = {"releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/ArrowItem;createArrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$bowDeathShot",
      min = 1,
      max = 1
   )
   private AbstractArrow goety_tinker$deathShotDev(ArrowItem factory, Level level, ItemStack ammo, LivingEntity shooter, Operation<AbstractArrow> original, ItemStack bow) {
      return DeathShot.createArrow(factory, level, ammo, shooter, ToolStack.from(bow), () -> (AbstractArrow)original.call(new Object[]{factory, level, ammo, shooter}));
   }

   @WrapOperation(
      method = {"m_5551_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/ArrowItem;m_6394_(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$bowDeathShot",
      min = 1,
      max = 1
   )
   private AbstractArrow goety_tinker$deathShotSrg(ArrowItem factory, Level level, ItemStack ammo, LivingEntity shooter, Operation<AbstractArrow> original, ItemStack bow) {
      return DeathShot.createArrow(factory, level, ammo, shooter, ToolStack.from(bow), () -> (AbstractArrow)original.call(new Object[]{factory, level, ammo, shooter}));
   }
}
