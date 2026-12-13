package com.goety_tinker;

import com.Polarice3.Goety.common.enchantments.ModEnchantments;
import com.Polarice3.Goety.config.ItemConfig;
import com.Polarice3.Goety.utils.SEHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.definition.module.weapon.SweepWeaponAttack;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import java.util.function.BiPredicate;

public final class ScytheCombat {
    private ScytheCombat() {}
    private record CircleHit(ToolAttackContext context, float bonus) {}
    private static final ThreadLocal<CircleHit> CURRENT = new ThreadLocal<>();

    public static float sweepBonus(IToolStackView tool, float damage) {
        return damage * tool.getVolatileData().getFloat(SweepWeaponAttack.SWEEP_PERCENT);
    }

    // 只在同步副击期间持有上下文；嵌套攻击退出时恢复外层，异常也不能遗留引用。
    public static boolean performCircleHit(IToolStackView tool, ToolAttackContext hit, float bonus,
            BiPredicate<IToolStackView, ToolAttackContext> attack) {
        if (bonus == 0) return attack.test(tool, hit);
        CircleHit parent = CURRENT.get();
        CURRENT.set(new CircleHit(hit, bonus));
        try {
            return attack.test(tool, hit);
        } finally {
            if (parent == null) CURRENT.remove();
            else CURRENT.set(parent);
        }
    }

    public static float addCircleBonus(ToolAttackContext hit, float damage) {
        if (!hit.isExtraAttack()) return damage;
        CircleHit current = CURRENT.get();
        if (current == null) {
            CURRENT.remove();
            return damage;
        }
        return current.context() == hit ? damage + current.bonus() : damage;
    }

    static void absorb(IToolStackView tool, ToolAttackContext context, Player player) {
        LivingEntity target = context.getLivingTarget();
        if (target == null || (context.isExtraAttack() && target instanceof OwnableEntity owned
                && owned.getOwner() == player) || SEHelper.getSoulGiven(target) <= 0) return;
        ItemStack stack = player.getItemBySlot(context.getSlotType());
        int level = tool.isSameStack(stack) ? stack.getEnchantmentLevel(ModEnchantments.SOUL_EATER.get()) : 0;
        SEHelper.increaseSouls(player, ItemConfig.DarkScytheSouls.get() * Mth.clamp(1 + level, 1, 10));
    }
}
