package com.goety_tinker.compat;

import com.goety_tinker.GoetyTinker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.item.armor.ModifiableArmorItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tools.data.ModifierIds;

@Mod.EventBusSubscriber(modid = GoetyTinker.ID)
public final class OverslimeArmorEvents {
    private static final EquipmentSlot[] ARMOR = {
        EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };

    private OverslimeArmorEvents() {}

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity wearer = event.getEntity();
        if (wearer instanceof Player || !(wearer.level() instanceof ServerLevel level) || !wearer.isAlive()) {
            return;
        }

        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = wearer.getItemBySlot(slot);
            if (stack.isEmpty() || !(stack.getItem() instanceof ModifiableArmorItem armor)
                    || armor.getEquipmentSlot() != slot) {
                continue;
            }
            ToolStack tool = ToolStack.from(stack);
            tool.ensureHasData();
            // Let the two native hooks decide when to run, without ticking unrelated inventory effects.
            for (ModifierEntry entry : tool.getModifierList()) {
                if (entry.matches(ModifierIds.overgrowth) || entry.matches(ModifierIds.overburn)) {
                    entry.getHook(ModifierHooks.INVENTORY_TICK).onInventoryTick(
                            tool, entry, level, wearer, slot.getIndex(), false, true, stack);
                }
            }
        }
    }
}
