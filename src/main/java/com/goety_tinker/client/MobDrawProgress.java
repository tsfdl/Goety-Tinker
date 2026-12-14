package com.goety_tinker.client;

import com.goety_tinker.compat.ServantCrossbow;
import com.goety_tinker.compat.ServantLongbow;
import com.goety_tinker.tinkering.MobLongbow;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.world.entity.LivingEntity;
import slimeknights.tconstruct.library.tools.helper.ToolDamageUtil;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public final class MobDrawProgress {
    private MobDrawProgress() {}

    // Same eligibility as the firing helpers, but ToolStack.from can attach NBT on untagged stacks.
    public static boolean bow(LivingEntity mob, ItemStack stack) {
        return ServantLongbow.supports(mob) && MobLongbow.isLongbow(stack.getItem()) && !ToolDamageUtil.isBroken(stack);
    }

    public static boolean crossbow(LivingEntity mob, ItemStack stack) {
        return ServantCrossbow.supports(mob) && ServantCrossbow.isCrossbow(stack.getItem()) && !ToolDamageUtil.isBroken(stack);
    }

    public static int duration(Mob mob, ItemStack stack) {
        int saved = ModifierUtil.getPersistentInt(stack, GeneralInteractionModifierHook.KEY_DRAWTIME, -1);
        return saved > 0 ? saved : calculate(mob, stack);
    }

    private static int calculate(Mob mob, ItemStack stack) {
        // Unlike startDrawing, this query does not store a draw time on the client.
        return Math.max(1, GeneralInteractionModifierHook.getDrawtime(ToolStack.copyFrom(stack), mob, 1.0F));
    }

    public static ItemPropertyFunction withFallback(ItemPropertyFunction original) {
        return (stack, level, entity, seed) -> {
            float value = original.call(stack, level, entity, seed);
            if (value != 0 || !(entity instanceof Mob mob) || !mob.isUsingItem() || mob.getUseItem() != stack
                || ModifierUtil.getPersistentInt(stack, GeneralInteractionModifierHook.KEY_DRAWTIME, -1) != -1
                || !(bow(mob, stack) || crossbow(mob, stack))) {
                return value;
            }
            return (float)mob.getTicksUsingItem() / calculate(mob, stack);
        };
    }
}
