package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

// Addons calling the shared factory have no per-shooter arrow-return hook. Return the real projectile here.
@Mixin(ProjectileUtil.class)
abstract class MobArrowFactoryMixin {
    @WrapMethod(method="getMobArrow", require=1)
    private static AbstractArrow goety_tinker$factory(LivingEntity owner, ItemStack ammo, float power, Operation<AbstractArrow> original) {
        if (!MobLongbow.acceptsFactory(owner)) return original.call(owner,ammo,power);
        return MobLongbow.finishArrow(owner, MobLongbow.createArrow(owner,ammo,power,original::call));
    }
}
