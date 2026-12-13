package com.goety_tinker.mixin;

import com.goety_tinker.ScytheCombat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

@Mixin(value = ToolAttackUtil.class, remap = false)
public abstract class CircleAttackDamageMixin {
    // 3.12.1.231：常规伤害钩子早于蓄力缩放；在缩放后修改伤害局部量，避免增量再次缩放。
    @ModifyVariable(method = "performAttack(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lslimeknights/tconstruct/library/tools/context/ToolAttackContext;)Z",
            index = 3, require = 1, allow = 1, at = @At(value = "INVOKE",
            target = "Lslimeknights/tconstruct/library/tools/context/ToolAttackContext;getLivingTarget()Lnet/minecraft/world/entity/LivingEntity;"))
    private static float goety_tinker$bonus(float damage, IToolStackView tool, ToolAttackContext context) {
        return ScytheCombat.addCircleBonus(context, damage);
    }
}
