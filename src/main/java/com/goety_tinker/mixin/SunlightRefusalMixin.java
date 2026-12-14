package com.goety_tinker.mixin;

import com.Polarice3.Goety.utils.MiscCapHelper;
import com.goety_tinker.ModEffects;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 仅扩展巫法 isSunscreen 的返回值，让现有亮度判定也识别阳光拒止。
 * 原生 setSunscreen 会改写其他来源共用的计时并发包，不能独立跟随效果移除。
 * 保留原判定及巫法对其他亮度相关行为的影响，不直接修改 Entity。
 */
@Mixin(value = MiscCapHelper.class, remap = false)
public abstract class SunlightRefusalMixin {
    @ModifyReturnValue(method = "isSunscreen(Lnet/minecraft/world/entity/LivingEntity;)Z",
            at = @At("RETURN"), require = 1, allow = 1)
    private static boolean goety_tinker$includeSunlightRefusal(boolean original, LivingEntity entity) {
        return original || entity.hasEffect(ModEffects.SUNLIGHT_REFUSAL.get());
    }
}
