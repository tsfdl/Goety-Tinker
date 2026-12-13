package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.items.equipment.DarkScytheItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 巫法没有副伤公式钩子。仅改 1 + D*r 为 D*(1+r)，保留原有蓄力、选敌和灵魂能量逻辑。
@Mixin(value = DarkScytheItem.class, remap = false)
public abstract class DarkScytheSweepDamageMixin {
    private static final String HELPER = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;";
    private static final String RATIO = "(Lnet/minecraft/world/entity/LivingEntity;)F";

    @ModifyExpressionValue(method = "attackMobs", require = 1, allow = 1,
            // 固定版首个 1F 是副伤基数；末尾两个 1F 是音效参数，不能修改。
            at = @At(value = "CONSTANT", args = "floatValue=1.0", ordinal = 0))
    private float goety_tinker$removeFlatBase(float base) {
        return base - 1.0F;
    }

    // 开发与发行环境仅有一个名字命中。
    @ModifyExpressionValue(method = "attackMobs", require = 1, allow = 1, at = {
            @At(value = "INVOKE", target = HELPER + "getSweepingDamageRatio" + RATIO),
            @At(value = "INVOKE", target = HELPER + "m_44821_" + RATIO)})
    private float goety_tinker$includeBase(float ratio) {
        return 1.0F + ratio;
    }
}
