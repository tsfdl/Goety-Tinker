package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.projectiles.SwordProjectile;
import com.goety_tinker.compat.MagicSwordHit;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Goety attributes damage to the owner, so a Forge hurt event cannot reliably identify the sword stack.
@Mixin(value = SwordProjectile.class, remap = false)
abstract class MagicSwordHitMixin {
    // 2.5.61.1: at the fire-aspect read, slot 4 already holds the float knockback level, slot 3 the base.
    // Keeping this before the positive-level test also handles swords without a vanilla enchantment.
    @ModifyVariable(method = {"onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V", "m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V"},
        index = 4, at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/minecraft/world/item/ItemStack;getEnchantmentLevel(Lnet/minecraft/world/item/enchantment/Enchantment;)I"),
        require = 1, allow = 1)
    private float goety_tinker$knockback(float original, EntityHitResult result, @Local(index = 3) float base,
                                        @Share("swordHit") LocalRef<MagicSwordHit> shared) {
        MagicSwordHit hit = MagicSwordHit.create((SwordProjectile)(Object)this, result, base, original * 0.5F);
        shared.set(hit);
        return hit == null ? original : hit.knockbackLevels(original);
    }

    @ModifyExpressionValue(method = {"onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V", "m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V"},
        at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageBonus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/MobType;)F"),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;m_44833_(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/MobType;)F")
        }, require = 1, allow = 1)
    private float goety_tinker$slayers(float original, @Share("swordHit") LocalRef<MagicSwordHit> shared) {
        MagicSwordHit hit = shared.get();
        return hit == null ? original : hit.damageBonus(original);
    }

    // Only reached after hurt returned true for a living target with a living owner.
    @Inject(method = {"onHitEntity(Lnet/minecraft/world/phys/EntityHitResult;)V", "m_5790_(Lnet/minecraft/world/phys/EntityHitResult;)V"},
        at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lcom/Polarice3/Goety/utils/ItemHelper;setItemEffect(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)V"),
        require = 1, allow = 1)
    private void goety_tinker$effects(EntityHitResult result, CallbackInfo ci, @Share("swordHit") LocalRef<MagicSwordHit> shared) {
        MagicSwordHit hit = shared.get();
        if (hit != null) hit.afterHit();
    }
}
