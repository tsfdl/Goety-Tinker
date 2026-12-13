package com.goety_tinker;

import com.Polarice3.Goety.api.items.magic.IWand;
import com.Polarice3.Goety.api.magic.SpellType;
import com.Polarice3.Goety.common.items.ModItems;
import com.Polarice3.Goety.common.items.capability.SoulUsingItemCapability;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.definition.ToolDefinition;
import slimeknights.tconstruct.library.tools.item.ModifiableItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public final class StaffItem extends ModifiableItem implements IWand {
    private static final ToolDefinition DEFINITION = ToolDefinition.create(new ResourceLocation(GoetyTinker.ID, "staff"));

    public StaffItem() {
        super(new Properties().stacksTo(1), DEFINITION, 1);
    }

    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(StaffClientModels.staffExtension());
    }

    private static DarkWand wand() {
        return (DarkWand) ModItems.DARK_WAND.get();
    }

    @Override public SpellType getSpellType() { return SpellType.NONE; }
    @Override public List<SpellType> getSpellTypes() { return List.of(); }

    // The transformed caller carries this snapshot across the original invocation on its operand stack.
    public static List<SpellType> forFactionQuery(IWand wand, ItemStack stack) {
        return wand instanceof StaffItem && stack.getItem() == wand ? factions(stack) : null;
    }

    public static SpellType resolveFactionQuery(List<SpellType> types, SpellType original) {
        return types == null || types.isEmpty() ? original : types.get(0);
    }

    public static List<SpellType> resolveFactionQuery(List<SpellType> types, List<SpellType> original) {
        return types == null ? original : types;
    }

    public static List<SpellType> factions(ItemStack stack) {
        if (!(stack.getItem() instanceof StaffItem) || !MaterialRegistry.isFullyLoaded()) {
            return List.of();
        }
        var materials = ToolStack.from(stack).getMaterials();
        var stat = StaffMaterials.Core.TYPE.getId();
        if (materials.isEmpty() || !MaterialRegistry.getInstance().hasUniqueTraits(materials.get(0).getId(), stat)) {
            return List.of();
        }
        return MaterialRegistry.getInstance().getTraits(materials.get(0).getId(), stat).stream()
                .map(entry -> entry.getModifier())
                .filter(StaffMaterials.Faction.class::isInstance)
                .map(modifier -> ((StaffMaterials.Faction) modifier).type())
                .distinct().toList();
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag nbt) {
        return new StaffCapabilities(super.initCapabilities(stack, nbt), new SoulUsingItemCapability(stack));
    }

    @Override public CompoundTag getShareTag(ItemStack stack) { return IWand.super.getShareTag(stack); }
    @Override public void readShareTag(ItemStack stack, CompoundTag tag) { IWand.super.readShareTag(stack, tag); }

    private record StaffCapabilities(ICapabilityProvider tool, SoulUsingItemCapability focus)
            implements ICapabilitySerializable<Tag> {
        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            return capability == ForgeCapabilities.ITEM_HANDLER
                    ? focus.getCapability(capability, side) : tool.getCapability(capability, side);
        }

        @Override public Tag serializeNBT() { return focus.serializeNBT(); }
        @Override public void deserializeNBT(Tag tag) {
            if (tag instanceof CompoundTag) {
                focus.deserializeNBT(tag);
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (ToolStack.from(stack).isBroken()) {
            return InteractionResultHolder.pass(stack);
        }
        if (StaffInteraction.isModifierInput(player, hand)) {
            return super.use(level, player, hand);
        }
        clearBeforeCast(stack, player);
        return wand().use(level, player, hand);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        return StaffInteraction.isModifierInput(context.getPlayer(), context.getHand()) && !ToolStack.from(stack).isBroken()
                ? super.onItemUseFirst(stack, context) : InteractionResult.PASS;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (ToolStack.from(stack).isBroken()) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (StaffInteraction.isModifierInput(player, context.getHand())) {
            return super.useOn(context);
        }
        clearBeforeCast(stack, player);
        return wand().useOn(context);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (ToolStack.from(stack).isBroken()) {
            return InteractionResult.PASS;
        }
        if (StaffInteraction.isModifierInput(player, hand)) {
            return super.interactLivingEntity(stack, player, target, hand);
        }
        clearBeforeCast(stack, player);
        return wand().interactLivingEntity(stack, player, target, hand);
    }

    private static void clearBeforeCast(ItemStack stack, Player player) {
        if (player == null || player.getUseItem() != stack) {
            StaffInteraction.clearInactive(stack);
        }
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        // Let Goety consume servant commands before Tinkers' handles melee attacks.
        if (wand().onLeftClickEntity(stack, player, target)) {
            return true;
        }
        return super.onLeftClickEntity(stack, player, target);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        wand().inventoryTick(stack, level, entity, slot, selected);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return StaffInteraction.usesModifiers(stack) ? super.getUseDuration(stack) : wand().getUseDuration(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return StaffInteraction.usesModifiers(stack) ? super.getUseAnimation(stack) : wand().getUseAnimation(stack);
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        // Do not transfer a modifier use to a new wand; a synced copy of the active stack is not a swap.
        if (StaffInteraction.isLocalModifierUse(oldStack) && oldStack != newStack
                && !StaffInteraction.acceptClientSnapshot(oldStack, newStack)) {
            return false;
        }
        return super.canContinueUsing(oldStack, newStack);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ToolAction action) {
        if (action != ToolActions.SHIELD_BLOCK) {
            return super.canPerformAction(stack, action);
        }
        ToolStack tool = ToolStack.from(stack);
        ModifierEntry active = StaffInteraction.activeModifier(tool);
        return stack.getCount() == 1 && !tool.isBroken() && active != ModifierEntry.EMPTY
                && active.getHook(ModifierHooks.TOOL_ACTION).canPerformAction(tool, active, action);
    }
    @Override public int SoulUse(LivingEntity entity, ItemStack stack) { return wand().SoulUse(entity, stack); }
    @Override public int ShotsFired(ItemStack stack) { return wand().ShotsFired(stack); }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        ToolStack tool = ToolStack.from(stack);
        ModifierEntry active = StaffInteraction.activeModifier(tool);
        if (active != ModifierEntry.EMPTY || StaffInteraction.isLocalModifierUse(stack)) {
            if (tool.isBroken() || active == ModifierEntry.EMPTY) {
                entity.stopUsingItem();
            } else {
                super.onUseTick(level, entity, stack, remaining);
            }
            return;
        }
        if (tool.isBroken()) {
            // Let Goety apply its normal release cooldown before vanilla stops use.
            entity.releaseUsingItem();
            return;
        }
        wand().onUseTick(level, entity, stack, remaining);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (StaffInteraction.activeModifier(ToolStack.from(stack)) != ModifierEntry.EMPTY) {
            super.releaseUsing(stack, level, entity, remaining);
        } else if (!StaffInteraction.isLocalModifierUse(stack)) {
            // Even a broken staff must let the native spell end its active use.
            wand().releaseUsing(stack, level, entity, remaining);
        }
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity entity, int remaining) {
        if (StaffInteraction.usesModifiers(stack)) {
            try {
                super.onStopUsing(stack, entity, remaining);
            } finally {
                try {
                    StaffInteraction.clearClientSnapshotOnStop(stack, entity);
                } finally {
                    StaffInteraction.forget(stack);
                }
            }
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ToolStack tool = ToolStack.from(stack);
        if (StaffInteraction.activeModifier(tool) != ModifierEntry.EMPTY) {
            return tool.isBroken() ? stack : super.finishUsingItem(stack, level, entity);
        }
        return tool.isBroken() || StaffInteraction.isLocalModifierUse(stack) ? stack : wand().finishUsingItem(stack, level, entity);
    }
}
