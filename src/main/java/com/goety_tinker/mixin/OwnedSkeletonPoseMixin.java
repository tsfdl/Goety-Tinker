package com.goety_tinker.mixin;

import com.Polarice3.Goety.client.render.model.SkeletonVillagerModel;
import com.Polarice3.Goety.client.render.model.SunkenSkeletonModel;
import com.Polarice3.Goety.common.entities.neutral.Owned;
import com.goety_tinker.client.MobDrawProgress;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Goety tests concrete item classes before animation; setupAnim already accepts ProjectileWeaponItem.
@Mixin(value = {SkeletonVillagerModel.class, SunkenSkeletonModel.class}, remap = false)
abstract class OwnedSkeletonPoseMixin {
    @Definition(id = "Bow", type = BowItem.class)
    @Expression("? instanceof Bow")
    @ModifyExpressionValue(method = "prepareMobModel(Lcom/Polarice3/Goety/common/entities/neutral/Owned;FFF)V",
        at = @At("MIXINEXTRAS:EXPRESSION"), require = 1, allow = 1)
    private boolean goety_tinker$mainBow(boolean original, Owned mob) {
        return original || MobDrawProgress.bow(mob, mob.getMainHandItem());
    }

    @Definition(id = "Crossbow", type = CrossbowItem.class)
    @Expression("? instanceof Crossbow")
    @ModifyExpressionValue(method = "prepareMobModel(Lcom/Polarice3/Goety/common/entities/neutral/Owned;FFF)V",
        at = @At("MIXINEXTRAS:EXPRESSION"), require = 1, allow = 1)
    private boolean goety_tinker$mainCrossbow(boolean original, Owned mob) {
        return original || MobDrawProgress.crossbow(mob, mob.getMainHandItem());
    }
}
