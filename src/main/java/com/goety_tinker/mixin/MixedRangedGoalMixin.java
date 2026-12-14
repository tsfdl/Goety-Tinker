package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.undead.skeleton.SunkenSkeletonServant;
import com.Polarice3.Goety.common.entities.neutral.AbstractHauntedArmor;
import com.Polarice3.Goety.common.entities.hostile.servants.SkeletonVillagerServant;
import com.goety_tinker.compat.ServantCrossbow;
import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// These goal selectors run before the public goals and only recognize vanilla classes.
@Mixin(value={SunkenSkeletonServant.class, AbstractHauntedArmor.class, SkeletonVillagerServant.class}, remap=false)
abstract class MixedRangedGoalMixin {
    // The three independent Item predicates have no Forge hook. Exclude the ItemStack crossbow test.
    @com.llamalad7.mixinextras.injector.ModifyReturnValue(method={
        "lambda$performRangedAttack$1(Lnet/minecraft/world/item/Item;)Z",
        "lambda$performRangedAttack$2(Lnet/minecraft/world/item/Item;)Z"}, at=@At("RETURN"), require=1, allow=1)
    private static boolean goety_tinker$ammoHand(boolean vanilla, net.minecraft.world.item.Item item) {
        return vanilla || MobLongbow.isLongbow(item);
    }

    @ModifyExpressionValue(method="reassessWeaponGoal", at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/projectile/ProjectileUtil;getWeaponHoldingHand(Lnet/minecraft/world/entity/LivingEntity;Ljava/util/function/Predicate;)Lnet/minecraft/world/InteractionHand;"),require=1)
    private net.minecraft.world.InteractionHand goety_tinker$hand(net.minecraft.world.InteractionHand original) {
        LivingEntity mob = (LivingEntity)(Object)this;
        ItemStack main = mob.getMainHandItem();
        if (MobLongbow.isUsable(main) || ServantCrossbow.isUsable(mob,main)) return net.minecraft.world.InteractionHand.MAIN_HAND;
        if (main.getItem() instanceof BowItem || main.getItem() instanceof CrossbowItem) return original;
        ItemStack off = mob.getOffhandItem();
        return MobLongbow.isUsable(off) || ServantCrossbow.isUsable(mob,off) ? net.minecraft.world.InteractionHand.OFF_HAND : original;
    }

    @Definition(id="Bow",type=BowItem.class) @Expression("? instanceof Bow")
    @ModifyExpressionValue(method="reassessWeaponGoal",at=@At("MIXINEXTRAS:EXPRESSION"),require=1,allow=1)
    private boolean goety_tinker$bow(boolean vanilla,@com.llamalad7.mixinextras.sugar.Local ItemStack selected) {
        return vanilla || MobLongbow.isUsable(selected);
    }

    @Definition(id="Crossbow",type=CrossbowItem.class) @Expression("? instanceof Crossbow")
    @ModifyExpressionValue(method="reassessWeaponGoal",at=@At("MIXINEXTRAS:EXPRESSION"),require=1,allow=1)
    private boolean goety_tinker$crossbow(boolean vanilla,@com.llamalad7.mixinextras.sugar.Local ItemStack selected) {
        return vanilla || ServantCrossbow.isUsable((LivingEntity)(Object)this,selected);
    }

}
