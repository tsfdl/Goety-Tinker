package com.goety_tinker.mixin;

import com.Polarice3.Goety.utils.CuriosFinder;
import com.goety_tinker.tinkering.DeathShot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import slimeknights.tconstruct.library.tools.item.ModifiableArrowItem;

@Mixin(value = ModifiableArrowItem.class, remap = false)
public abstract class ModifiableArrowItemDeathArrowMixin {
    // 材料箭覆写造箭方法，绕过巫法对 ArrowItem 的套装判定。仅命中时在原箭初始化前替换，避免重复绑定词条。
    @Inject(method = {
        "createArrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;",
        "m_6394_(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/entity/projectile/AbstractArrow;"
    }, at = @At("HEAD"), cancellable = true, require = 1, allow = 1)
    private void goety_tinker$unholyMaterialArrow(Level level, ItemStack ammo, LivingEntity shooter,
                                                  CallbackInfoReturnable<AbstractArrow> cir) {
        if (!ammo.isEmpty() && ammo.getItem() instanceof ModifiableArrowItem && CuriosFinder.hasUnholySet(shooter)) {
            cir.setReturnValue(DeathShot.materialArrow(level, ammo, shooter));
        }
    }
}
