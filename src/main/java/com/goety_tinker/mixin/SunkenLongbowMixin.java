package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.undead.skeleton.SunkenSkeletonServant;
import com.Polarice3.Goety.common.entities.projectiles.Harpoon;
import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;

// Direct construction bypasses ProjectileUtil. Change only the base read before both native bonuses.
@Mixin(value = SunkenSkeletonServant.class, remap = false)
abstract class SunkenLongbowMixin {
    @Group(name = "goety_tinker$harpoonBase", min = 1, max = 1)
    @ModifyExpressionValue(method = "getArrow", at = @At(value = "INVOKE",
        target = "Lcom/Polarice3/Goety/common/entities/projectiles/Harpoon;getBaseDamage()D"), require = 0)
    private double goety_tinker$baseDev(double base, ItemStack ammo, float power, @Local Harpoon arrow) {
        return MobLongbow.harpoonBase((SunkenSkeletonServant)(Object)this, arrow, ammo, base);
    }

    @Group(name = "goety_tinker$harpoonBase", min = 1, max = 1)
    @ModifyExpressionValue(method = "getArrow", at = @At(value = "INVOKE",
        target = "Lcom/Polarice3/Goety/common/entities/projectiles/Harpoon;m_36789_()D"), require = 0)
    private double goety_tinker$baseSrg(double base, ItemStack ammo, float power, @Local Harpoon arrow) {
        return MobLongbow.harpoonBase((SunkenSkeletonServant)(Object)this, arrow, ammo, base);
    }
}
