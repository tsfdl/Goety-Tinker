package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.AbstractIllagerServant;
import com.goety_tinker.tinkering.MobLongbow;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractArrow.Pickup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.tools.entity.ModifiableArrow;

// Arrow factories and entity persistence have no shared material-ammo hook. Preserve the original projectile.
@Mixin(
   value = {ModifiableArrow.class},
   remap = false
)
public abstract class ModifiableArrowMobEffectsMixin extends AbstractArrow {
   @Unique
   private static final String GOETY_TINKER_RECLAIM = "goety_tinker:player_reclaim";
   @Shadow
   private boolean reclaim;

   protected ModifiableArrowMobEffectsMixin(EntityType<? extends AbstractArrow> type, Level level) {
      super(type, level);
   }

   @Inject(
      method = {"onCreate(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;"},
      at = {@At(
   value = "INVOKE",
   target = "Lslimeknights/tconstruct/tools/entity/ModifiableArrow;setStack(Lnet/minecraft/world/item/ItemStack;)V",
   shift = Shift.AFTER
)},
      require = 1,
      allow = 1
   )
   private void goety_tinker$restrictReclaim(ItemStack ammo, LivingEntity shooter, CallbackInfoReturnable<IToolStackView> cir) {
      boolean servantReclaim = shooter instanceof AbstractIllagerServant && (ammo.getTag() == null || !ammo.getTag().getBoolean("tic_infinity"));
      this.reclaim = this.reclaim && (shooter instanceof Player || servantReclaim);
      if (this.reclaim && servantReclaim) {
         this.pickup = Pickup.ALLOWED;
      }

   }

   @Inject(
      method = {"addAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V", "m_7380_(Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At("TAIL")},
      require = 1,
      allow = 1
   )
   private void goety_tinker$saveReclaim(CompoundTag tag, CallbackInfo ci) {
      tag.putBoolean("goety_tinker:player_reclaim", this.reclaim);
   }

   @Inject(
      method = {"readAdditionalSaveData(Lnet/minecraft/nbt/CompoundTag;)V", "m_7378_(Lnet/minecraft/nbt/CompoundTag;)V"},
      at = {@At("TAIL")},
      require = 1,
      allow = 1
   )
   private void goety_tinker$loadReclaim(CompoundTag tag, CallbackInfo ci) {
      this.reclaim = this.reclaim && (!tag.contains("goety_tinker:player_reclaim") || tag.getBoolean("goety_tinker:player_reclaim"));
   }

   protected void doPostHurtEffects(LivingEntity target) {
      super.doPostHurtEffects(target);
      MobLongbow.applyMobArrowEffects(this, target);
   }
}
