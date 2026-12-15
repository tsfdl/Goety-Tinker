package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.events.ModEvents;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Slice;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.armor.ProtectionModifierHook;
import slimeknights.tconstruct.library.modifiers.modules.build.EnchantmentModule;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.tools.data.ModifierIds;

// 巫法只读盔甲的附魔 NBT，外部受伤事件不能把词条合入同一次减伤和上限。
@Mixin(value = ModEvents.class, remap = false)
public abstract class HellfireProtectionMixin {
    private static final String ABSORB = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterMagicAbsorb(FF)F";

    // 只匹配狱火配置分支内的 k > 0；用 -1 放行 k == 0，不向原版整数点数里塞占位值。
    @Expression("? > @(0)")
    @ModifyExpressionValue(method = "HurtEvent", at = @At("MIXINEXTRAS:EXPRESSION"),
        slice = @Slice(from = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getDamageProtection(ILnet/minecraft/world/damagesource/DamageSource;)I"),
            to = @At(value = "INVOKE", target = ABSORB, ordinal = 1, remap = true)),
        require = 1, allow = 1, remap = false)
    private static int goety_tinker$hellfireThreshold(int zero, LivingHurtEvent event,
                                                     @Share("hellfireProtection") LocalFloatRef shared) {
        var victim = event.getEntity();
        var equipment = new EquipmentContext(victim);
        var fire = victim.damageSources().inFire();
        float points = 0.0F;
        for (var entry : equipment.iterateTools()) {
            var modifier = entry.modifier();
            if (ModifierIds.fireProtection.equals(modifier.getId())) {
                // 巫法未计入虚拟附魔，不能再扣除它。其余模块按 AllMerger 的原顺序传递累计值。
                ProtectionModifierHook hook = modifier.getHook(ModifierHooks.PROTECTION);
                var modules = hook instanceof ProtectionModifierHook.AllMerger merger
                    ? merger.modules() : java.util.List.of(hook);
                for (var module : modules) {
                    if (module instanceof EnchantmentModule.Protection) continue;
                    points = module.getProtectionModifier(entry.tool(), modifier, equipment, entry.slot(), fire, points);
                }
            }
        }
        shared.set(points);
        return points > 0.0F ? -1 : zero;
    }

    // 第一次吸收属于魔法火焰，第二次才是狱火。原版参数已减半，仅追加词条的一半。
    @ModifyArg(method = "HurtEvent", index = 1,
        at = @At(value = "INVOKE", target = ABSORB, ordinal = 1, remap = true),
        require = 1, allow = 1, remap = false)
    private static float goety_tinker$hellfireProtection(float original,
                                                        @Share("hellfireProtection") LocalFloatRef shared) {
        float points = shared.get();
        return points > 0.0F ? original + points / 2.0F : original;
    }
}
