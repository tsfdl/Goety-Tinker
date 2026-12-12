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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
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
        return ToolStack.from(stack).isBroken() ? InteractionResultHolder.pass(stack) : wand().use(level, player, hand);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return ToolStack.from(context.getItemInHand()).isBroken() ? InteractionResult.PASS : wand().useOn(context);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        return ToolStack.from(stack).isBroken() ? InteractionResult.PASS : wand().interactLivingEntity(stack, player, target, hand);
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

    @Override public int getUseDuration(ItemStack stack) { return wand().getUseDuration(stack); }
    @Override public UseAnim getUseAnimation(ItemStack stack) { return wand().getUseAnimation(stack); }
    @Override public int SoulUse(LivingEntity entity, ItemStack stack) { return wand().SoulUse(entity, stack); }
    @Override public int ShotsFired(ItemStack stack) { return wand().ShotsFired(stack); }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (ToolStack.from(stack).isBroken()) {
            entity.stopUsingItem();
            return;
        }
        wand().onUseTick(level, entity, stack, remaining);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        // Even a broken staff must let the native spell end its active use.
        wand().releaseUsing(stack, level, entity, remaining);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        return ToolStack.from(stack).isBroken() ? stack : wand().finishUsingItem(stack, level, entity);
    }
}
