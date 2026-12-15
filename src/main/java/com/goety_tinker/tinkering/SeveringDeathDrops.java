package com.goety_tinker.tinkering;

import com.Polarice3.Goety.common.blocks.ModBlocks;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.Polarice3.Goety.utils.ItemHelper;
import com.Polarice3.Goety.utils.ModLootTables;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.recipe.modifiers.severing.SeveringRecipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class SeveringDeathDrops {
    private static final String DEFERRED = "goety_tinker:deferred_severing";
    private static final ResourceLocation TALL = new ResourceLocation("goety_tinker", "tools/severing/tall_skull");
    private static final ResourceLocation GOLEM = new ResourceLocation("goety_tinker", "tools/severing/hostile_redstone_golem");

    private SeveringDeathDrops() {}

    public interface Capture {
        boolean goety_tinker$isMainDeathLoot(LootContext context);
        void goety_tinker$rememberSevering(Pending pending);
        void goety_tinker$nativeTallSkull();
    }

    public record Pending(boolean golem, SeveringRecipe recipe, float chance) {}

    public static List<SeveringRecipe> defer(List<SeveringRecipe> recipes, ModifierEntry modifier, LootContext context) {
        if (recipes.isEmpty() || !(context.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof LivingEntity victim)
                || !(victim instanceof Capture capture)) return recipes;
        // Goety rolls a second loot table for tall skulls. Never roll our recipe again inside it.
        boolean extra = ModLootTables.TALL_SKULL.equals(context.getQueriedLootTableId());
        if (!extra && !capture.goety_tinker$isMainDeathLoot(context)) return recipes;
        boolean golem = !extra && victim.getType() == ModEntityType.HOSTILE_REDSTONE_GOLEM.get();
        ResourceLocation selected = golem ? GOLEM : TALL;
        List<SeveringRecipe> remaining = null;
        for (int i = 0; i < recipes.size(); i++) {
            SeveringRecipe recipe = recipes.get(i);
            if (selected.equals(recipe.getId())) {
                if (remaining == null) {
                    remaining = new ArrayList<>(recipes.subList(0, i));
                    if (!extra) {
                        float chance = recipe.getChance(modifier.getEffectiveLevel(), context.getLootingModifier());
                        if (victim.getType().is(TinkerTags.EntityTypes.RARE_MOBS)) chance *= 2;
                        capture.goety_tinker$rememberSevering(new Pending(golem, recipe, chance));
                    }
                }
            } else if (remaining != null) remaining.add(recipe);
        }
        return remaining == null ? recipes : remaining;
    }

    public static void finish(LivingEntity victim, Collection<ItemEntity> drops, Pending pending) {
        if (pending == null || victim.level().isClientSide) return;
        ItemStack output = pending.recipe().getOutput(victim).copy();
        if (output.isEmpty()) return;
        var nativeHead = pending.golem() ? ModBlocks.REDSTONE_GOLEM_SKULL_ITEM.get() : ModBlocks.TALL_SKULL_ITEM.get();
        for (ItemEntity drop : drops) {
            ItemStack stack = drop.getItem();
            if (!stack.isEmpty() && (stack.is(nativeHead) || stack.is(output.getItem()))) return;
        }
        if (!pending.golem()) {
            if (roll(victim, pending.chance(), output)) drops.add(ItemHelper.itemEntityDrop(victim, output));
            return;
        }
        // The golem can unload before tickDeath finishes. Store values only, not the loot context or attacker.
        CompoundTag data = new CompoundTag();
        data.putFloat("chance", pending.chance());
        data.put("output", output.save(new CompoundTag()));
        victim.getPersistentData().put(DEFERRED, data);
    }

    public static void clear(LivingEntity victim) {
        if (!victim.level().isClientSide) victim.getPersistentData().remove(DEFERRED);
    }

    public static void finishGolem(LivingEntity victim) {
        if (victim.level().isClientSide) return;
        CompoundTag root = victim.getPersistentData();
        if (!root.contains(DEFERRED, Tag.TAG_COMPOUND)) return;
        CompoundTag data = root.getCompound(DEFERRED);
        root.remove(DEFERRED);
        ItemStack output = ItemStack.of(data.getCompound("output"));
        if (!output.isEmpty() && roll(victim, data.getFloat("chance"), output)) victim.spawnAtLocation(output);
    }

    private static boolean roll(LivingEntity victim, float chance, ItemStack output) {
        var random = victim.level().getRandom();
        if (!(random.nextFloat() < chance)) return false;
        if (output.getCount() > 1) output.setCount(1 + random.nextInt(output.getCount()));
        return true;
    }
}
