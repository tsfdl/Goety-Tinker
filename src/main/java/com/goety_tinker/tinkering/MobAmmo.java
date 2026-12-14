package com.goety_tinker.tinkering;

import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.hook.ranged.BowAmmoModifierHook;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

/** One batch per native attack. Only a provider may debit its own inventory. */
public final class MobAmmo {
    private MobAmmo() {}

    public static AmmoRecovery.Batch load(IToolStackView tool, LivingEntity mob, ItemStack weapon, Predicate<ItemStack> supported) {
        ItemStack standard = skip(tool) ? ItemStack.EMPTY : mob.getProjectile(weapon);
        return supply(tool, mob, standard, supported, true);
    }

    public static ItemStack draw(IToolStackView tool, LivingEntity mob, ItemStack standard) {
        var weapon = (ProjectileWeaponItem)tool.getItem();
        Predicate<ItemStack> supported = stack -> stack.getItem() instanceof ArrowItem && weapon.getAllSupportedProjectiles().test(stack);
        var batch = supply(tool, mob, skip(tool) ? ItemStack.EMPTY : standard, supported, false);
        if (batch.stack().isEmpty()) throw new EmptyDraw(mob);
        return AmmoRecovery.remember(mob, batch);
    }

    public static void attack(LivingEntity mob, Runnable action) {
        try { AmmoRecovery.attack(mob, action); }
        catch (EmptyDraw empty) { if (empty.owner != mob) throw empty; }
    }

    private static final class EmptyDraw extends RuntimeException {
        private final LivingEntity owner;
        EmptyDraw(LivingEntity owner) { super(null, null, false, false); this.owner = owner; }
    }

    private static boolean skip(IToolStackView tool) {
        return tool.getVolatileData().getBoolean(BowAmmoModifierHook.SKIP_INVENTORY_AMMO);
    }

    private static AmmoRecovery.Batch supply(IToolStackView tool, LivingEntity mob, ItemStack standard,
                                    Predicate<ItemStack> supported, boolean crossbow) {
        int paid = 0;
        ItemStack hand = ItemStack.EMPTY;
        int before = 0;
        int wanted = BowAmmoModifierHook.getDesiredProjectiles(tool);
        ItemStack batch = ItemStack.EMPTY;
        Predicate<ItemStack> match = supported;
        while (batch.getCount() < wanted) {
            boolean supplied = false;
            for (var entry : tool.getModifierList()) {
                var provider = entry.getHook(ModifierHooks.BOW_AMMO);
                ItemStack found = provider.findAmmo(tool, entry, mob, standard, match);
                if (found.isEmpty() || (!crossbow && !(found.getItem() instanceof ArrowItem))
                        || (!batch.isEmpty() && !match.test(found))) continue;
                int take = Math.min(found.getCount(), wanted - batch.getCount());
                if (batch.isEmpty()) {
                    batch = found.copyWithCount(take);
                    ItemStack first = batch;
                    match = other -> ItemStack.isSameItemSameTags(first, other);
                } else batch.grow(take);
                int previous = found.getCount();
                boolean quiver = provider instanceof slimeknights.tconstruct.tools.modules.ranged.BulkQuiverModule
                        || provider instanceof slimeknights.tconstruct.tools.modules.ranged.TrickQuiverModule;
                provider.shrinkAmmo(tool, entry, mob, found, take);
                if (quiver && previous - found.getCount() == take && AmmoRecovery.finite(batch)) paid += take;
                supplied = true;
                break;
            }
            if (supplied) continue;
            if (standard.isEmpty() || !match.test(standard)) break;
            // Vanilla crossbows split one main projectile. Bow costs belong to the native shooter.
            if (batch.isEmpty()) batch = standard.copyWithCount(wanted);
            else batch.setCount(wanted);
            boolean real = AmmoRecovery.held(mob, standard) && AmmoRecovery.finite(standard);
            if (crossbow) {
                ItemStack removed = standard.split(1);
                if (real && removed.getCount() == 1) paid++;
            } else if (real) {
                hand = standard;
                before = standard.getCount();
            }
            break;
        }
        return new AmmoRecovery.Batch(batch, paid, hand, before);
    }
}
