package com.goety_tinker.tinkering;

import java.util.IdentityHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.tools.item.ModifiableArrowItem;

/** A receipt belongs to one draw, never to the arrow item returned to inventory. */
public final class AmmoRecovery {
    private static final String PAID = "goety_tinker:paid_arrows";
    private static final ThreadLocal<Draw> CURRENT = new ThreadLocal<>();
    private AmmoRecovery() {}

    public interface Linked {
        void goety_tinker$allowRecovery(boolean paid);
    }

    public record Batch(ItemStack stack, int paid, ItemStack hand, int before) {
        public CompoundTag save(CompoundTag tag) {
            if (stack.getItem() instanceof ModifiableArrowItem) tag.putInt(PAID, paid);
            return tag;
        }
    }

    static boolean finite(ItemStack stack) {
        return stack.getTag() == null || !stack.getTag().getBoolean("tic_infinity");
    }

    static boolean held(LivingEntity owner, ItemStack stack) {
        return owner.getMainHandItem() == stack || owner.getOffhandItem() == stack;
    }

    // Allocate the center first, then the remaining indices in launch order.
    public static boolean eligible(int index, int center, int paid) {
        return (index == center ? 0 : index < center ? index + 1 : index) < paid;
    }

    public static AbstractArrow loaded(AbstractArrow arrow, CompoundTag tag, ItemStack ammo, int index, int center, boolean player) {
        if (!(ammo.getItem() instanceof ModifiableArrowItem) || !(arrow instanceof Linked linked)) return arrow;
        if (player && !tag.contains(PAID)) return arrow;
        boolean paid = finite(ammo) && eligible(index, center, Math.min(ammo.getCount(), tag.getInt(PAID)));
        if (!player || !paid) linked.goety_tinker$allowRecovery(paid);
        return arrow;
    }

    private static final class Draw {
        final LivingEntity owner;
        final IdentityHashMap<ItemStack,Batch> batches = new IdentityHashMap<>();
        final IdentityHashMap<Batch,Linked> pending = new IdentityHashMap<>();
        final IdentityHashMap<ItemStack,Integer> uses = new IdentityHashMap<>();
        Draw(LivingEntity owner) { this.owner = owner; }
    }

    static void attack(LivingEntity owner, Runnable action) {
        Draw previous = CURRENT.get();
        Draw draw = new Draw(owner);
        CURRENT.set(draw);
        try {
            action.run();
            // Only credit an unambiguous debit of the original held stack, never a slot swap.
            draw.pending.forEach((batch, arrow) -> {
                ItemStack stack = batch.stack();
                ItemStack hand = batch.hand();
                if (draw.uses.get(hand) == 1 && held(owner, hand) && batch.before() - hand.getCount() == 1
                        && (hand.isEmpty() || ItemStack.isSameItemSameTags(hand, stack))) {
                    arrow.goety_tinker$allowRecovery(true);
                }
            });
        } finally {
            if (previous == null) CURRENT.remove(); else CURRENT.set(previous);
        }
    }

    static ItemStack remember(LivingEntity owner, Batch batch) {
        Draw draw = CURRENT.get();
        if (draw != null && draw.owner == owner && batch.stack().getItem() instanceof ModifiableArrowItem) {
            draw.batches.put(batch.stack(), batch);
            if (!batch.hand().isEmpty()) draw.uses.merge(batch.hand(), 1, Integer::sum);
        }
        return batch.stack();
    }

    static int beginVolley(LivingEntity owner, ItemStack stack, AbstractArrow primary) {
        Draw draw = CURRENT.get();
        if (draw == null || draw.owner != owner || !(primary instanceof Linked linked)) return 0;
        Batch batch = draw.batches.get(stack);
        if (batch == null || !finite(stack)) return 0;
        int paid = batch.paid();
        if (paid > 0) linked.goety_tinker$allowRecovery(true);
        else if (batch.before() > 0) draw.pending.put(batch, linked);
        draw.batches.remove(stack);
        return paid;
    }
}
