package com.goety_tinker;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.common.ForgeMod;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.ModifierManager;
import slimeknights.tconstruct.library.modifiers.hook.behavior.AttributesModifierHook;
import slimeknights.tconstruct.library.module.ModuleHookMap;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.tools.TinkerTools;
import java.util.UUID;
import java.util.function.BiConsumer;

public final class ScytheReachModifier extends Modifier implements AttributesModifierHook {
    private static final AttributeModifier REACH = new AttributeModifier(
            UUID.fromString("8445d48c-161d-46de-86be-d9763a0cf4f3"), "goety_tinker.scythe_reach",
            1.0D, AttributeModifier.Operation.ADDITION);

    static void register(ModifierManager.ModifierRegistrationEvent event) {
        event.registerStatic(new ModifierId(GoetyTinker.ID, "scythe_reach"), new ScytheReachModifier());
    }

    @Override
    protected void registerHooks(ModuleHookMap.Builder builder) {
        builder.addHook(this, ModifierHooks.ATTRIBUTES);
    }

    @Override
    public void addAttributes(IToolStackView tool, ModifierEntry entry, EquipmentSlot slot,
                              BiConsumer<Attribute, AttributeModifier> consumer) {
        if (slot == EquipmentSlot.MAINHAND && tool.getItem() == TinkerTools.scythe.get()) {
            consumer.accept(ForgeMod.ENTITY_REACH.get(), REACH);
        }
    }
}
