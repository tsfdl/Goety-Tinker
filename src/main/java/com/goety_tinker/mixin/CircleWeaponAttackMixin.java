package com.goety_tinker.mixin;

import com.goety_tinker.ScytheCombat;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.definition.module.weapon.CircleWeaponAttack;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

// 原生环扫不向副击传递主击伤害。在选敌前计算一次，只包装已有的副击调用。
@Mixin(value = CircleWeaponAttack.class, remap = false)
public abstract class CircleWeaponAttackMixin {
    @Inject(method = "afterMeleeHit", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lslimeknights/tconstruct/library/tools/context/ToolAttackContext;getAttacker()Lnet/minecraft/world/entity/LivingEntity;"))
    private void goety_tinker$prepare(IToolStackView tool, ToolAttackContext context, float damage,
            CallbackInfo ci, @Share("bonus") LocalFloatRef bonus) {
        bonus.set(ScytheCombat.sweepBonus(tool, damage));
    }

    @WrapOperation(method = "afterMeleeHit", require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lslimeknights/tconstruct/library/tools/helper/ToolAttackUtil;performAttack(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lslimeknights/tconstruct/library/tools/context/ToolAttackContext;)Z"))
    private boolean goety_tinker$dispatch(IToolStackView tool, ToolAttackContext hit,
            Operation<Boolean> original, @Share("bonus") LocalFloatRef bonus) {
        return ScytheCombat.performCircleHit(tool, hit, bonus.get(), original::call);
    }
}
