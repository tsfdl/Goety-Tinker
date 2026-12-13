package com.goety_tinker;

import com.Polarice3.Goety.common.items.ModItems;
import com.Polarice3.Goety.common.items.equipment.HammerItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegisterEvent;
import slimeknights.mantle.data.loadable.record.SingletonLoader;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.module.HookProvider;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.definition.module.weapon.MeleeHitToolHook;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import java.util.List;

public final class HammerAttackModule implements ToolModule, MeleeHitToolHook {
    private static final RecordLoadable<HammerAttackModule> LOADER = new SingletonLoader<>(new HammerAttackModule());
    private static final List<ModuleHook<?>> HOOKS = HookProvider.defaultHooks(ToolHooks.MELEE_HIT);

    static void register(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.RECIPE_SERIALIZER) {
            ToolModule.LOADER.register(ResourceLocation.fromNamespaceAndPath(GoetyTinker.ID, "hammer_attack"), LOADER);
        }
    }

    @Override public RecordLoadable<HammerAttackModule> getLoader() { return LOADER; }
    @Override public List<ModuleHook<?>> getDefaultHooks() { return HOOKS; }

    @Override
    public void afterMeleeHit(IToolStackView tool, ToolAttackContext context, float damage) {
        Player player = context.getPlayerAttacker();
        LivingEntity target = context.getLivingTarget();
        if (player == null || player.level().isClientSide || target == null || context.isExtraAttack()
                || context.isProjectile() || context.getSlotType() != EquipmentSlot.MAINHAND
                || context.getCooldown() <= 0.9F) return;
        ItemStack stack = player.getMainHandItem();
        if (!tool.isSameStack(stack)) return;
        // 用实际工具栈读取范围。只有 attackMobs 造成范围伤害，smash 只负责表现。
        HammerItem hammer = (HammerItem) ModItems.GREAT_HAMMER.get();
        hammer.attackMobs(target, player, stack);
        hammer.smash(stack, target, player);
    }
}
