package com.goety_tinker.mixin;

import com.goety_tinker.compat.ServantCrossbow;
import com.goety_tinker.tinkering.DeathShot;
import com.goety_tinker.tinkering.AmmoRecovery;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableCrossbowItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

// Arrow factories and entity persistence have no shared material-ammo hook. Preserve the original projectile.
@Mixin(
   value = {ModifiableCrossbowItem.class},
   remap = false
)
public abstract class ModifiableCrossbowDeathShotMixin {
   private static final String FIRE = "fireCrossbow(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/InteractionHand;Lnet/minecraft/nbt/CompoundTag;)V";

   // consumeAmmo splits the full batch even for mobs; no native switch for vanilla one-item loading.
   @WrapOperation(method={"releaseUsing", "m_5551_"}, at=@At(value="INVOKE",
      target="Lslimeknights/tconstruct/library/modifiers/hook/ranged/BowAmmoModifierHook;consumeAmmo(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/player/Player;Ljava/util/function/Predicate;)Lnet/minecraft/world/item/ItemStack;"), require=1, allow=1)
   private ItemStack goety_tinker$load(IToolStackView tool, ItemStack weapon, LivingEntity shooter,
         net.minecraft.world.entity.player.Player player, java.util.function.Predicate<ItemStack> supported, Operation<ItemStack> original,
         @Share("receipt") LocalRef<AmmoRecovery.Batch> receipt) {
      if (player == null && ServantCrossbow.loading(shooter, weapon)) {
         var batch = com.goety_tinker.tinkering.MobAmmo.load(tool, shooter, weapon, supported);
         receipt.set(batch);
         return batch.stack();
      }
      return original.call(tool, weapon, shooter, player, supported);
   }

   // The ammo hook cannot persist a receipt outside the item. Decorate only the loaded batch.
   @ModifyExpressionValue(method={"releaseUsing", "m_5551_"}, at={
      @At(value="INVOKE", target="Lnet/minecraft/world/item/ItemStack;save(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;"),
      @At(value="INVOKE", target="Lnet/minecraft/world/item/ItemStack;m_41739_(Lnet/minecraft/nbt/CompoundTag;)Lnet/minecraft/nbt/CompoundTag;")}, require=1, allow=1)
   private CompoundTag goety_tinker$saveReceipt(CompoundTag tag, @Share("receipt") LocalRef<AmmoRecovery.Batch> receipt,
         @Local(index=9) ItemStack loaded) {
      var batch = receipt.get();
      return batch != null && batch.stack() == loaded ? batch.save(tag) : tag;
   }

   @WrapWithCondition(
      method = {"releaseUsing(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V", "m_5551_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;I)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lslimeknights/tconstruct/library/tools/item/ranged/ModifiableCrossbowItem;fireCrossbow(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/InteractionHand;Lnet/minecraft/nbt/CompoundTag;)V"
)},
      require = 1,
      allow = 1
   )
   private boolean goety_tinker$waitForServantShot(IToolStackView tool, LivingEntity shooter, boolean creative, InteractionHand hand, CompoundTag ammo, @Local(argsOnly = true,index = 1) ItemStack stack) {
      return !ServantCrossbow.deferBrokenLoad(shooter, hand, stack);
   }

   @WrapOperation(
      method = {"fireCrossbow(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/InteractionHand;Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/Projectile;shoot(DDDFF)V"),
            @At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/Projectile;m_6686_(DDDFF)V")}, require=1, allow=1)
   private static void goety_tinker$aim(Projectile arrow, double x, double y, double z, float velocity, float accuracy,
         Operation<Void> original, IToolStackView tool, LivingEntity shooter, @Local(index=17) float spread,
         @Local(index=9) ItemStack ammo, @Local(index=11) int center, @Local(index=12) int index) {
      if (!ServantCrossbow.aim(shooter, tool, arrow, spread, velocity, accuracy, ammo, center == index)) original.call(arrow,x,y,z,velocity,accuracy);
   }

   @WrapOperation(
      method = {"fireCrossbow(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/InteractionHand;Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/ArrowItem;createArrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$crossbowDeathShot",
      min = 1,
      max = 1
   )
   private static AbstractArrow goety_tinker$deathShotDev(ArrowItem factory, Level level, ItemStack ammo, LivingEntity shooter, Operation<AbstractArrow> original, IToolStackView tool,
         @Local(argsOnly=true) CompoundTag loaded, @Local(index=11) int center, @Local(index=12) int index) {
      if (shooter instanceof com.Polarice3.Goety.common.entities.ally.undead.skeleton.SunkenSkeletonServant sunken && ServantCrossbow.aiming(tool)) {
         return ServantCrossbow.harpoon(sunken, ammo, original.call(factory, level, ammo, shooter));
      }
      AbstractArrow arrow = DeathShot.createArrow(factory, level, ammo, shooter, tool, () -> original.call(factory, level, ammo, shooter));
      return AmmoRecovery.loaded(arrow, loaded, ammo, index, center, shooter instanceof net.minecraft.world.entity.player.Player);
   }

   @WrapOperation(
      method = {"fireCrossbow(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/InteractionHand;Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At(
   value = "INVOKE",
   target = "Lnet/minecraft/world/item/ArrowItem;m_6394_(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
)},
      require = 0,
      expect = 0
   )
   @Group(
      name = "goety_tinker$crossbowDeathShot",
      min = 1,
      max = 1
   )
   private static AbstractArrow goety_tinker$deathShotSrg(ArrowItem factory, Level level, ItemStack ammo, LivingEntity shooter, Operation<AbstractArrow> original, IToolStackView tool,
         @Local(argsOnly=true) CompoundTag loaded, @Local(index=11) int center, @Local(index=12) int index) {
      if (shooter instanceof com.Polarice3.Goety.common.entities.ally.undead.skeleton.SunkenSkeletonServant sunken && ServantCrossbow.aiming(tool)) {
         return ServantCrossbow.harpoon(sunken, ammo, original.call(factory, level, ammo, shooter));
      }
      AbstractArrow arrow = DeathShot.createArrow(factory, level, ammo, shooter, tool, () -> original.call(factory, level, ammo, shooter));
      return AmmoRecovery.loaded(arrow, loaded, ammo, index, center, shooter instanceof net.minecraft.world.entity.player.Player);
   }

   // The mob callback already plays the launch sound. Do not duplicate it in the launcher.
   @WrapWithCondition(method="fireCrossbow(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lnet/minecraft/world/entity/LivingEntity;ZLnet/minecraft/world/InteractionHand;Lnet/minecraft/nbt/CompoundTag;)V",
      at={@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"),
          @At(value="INVOKE",target="Lnet/minecraft/world/level/Level;m_6263_(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V")},require=1,allow=1)
   private static boolean goety_tinker$launcherSound(Level level, net.minecraft.world.entity.player.Player player, double x, double y, double z,
         net.minecraft.sounds.SoundEvent sound, net.minecraft.sounds.SoundSource source, float volume, float pitch, @Local(argsOnly=true) IToolStackView tool) {
      return !ServantCrossbow.aiming(tool);
   }
}
