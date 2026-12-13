package com.goety_tinker;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.modifiers.hook.interaction.GeneralInteractionModifierHook;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

public final class StaffInteraction {
    private static final ThreadLocal<Source> SOURCE = new ThreadLocal<>();
    // ItemStack uses identity equality. Neither a saved stack nor its owner is kept alive by this map.
    private static final Map<ItemStack, HeldUse> HELD = Collections.synchronizedMap(new WeakHashMap<>());

    private StaffInteraction() {}

    public static boolean isStaff(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof StaffItem;
    }

    public static boolean isModifierInput(Player player, InteractionHand hand) {
        Source source = SOURCE.get();
        return source != null && player != null && source.player == player && source.includes(hand)
                && isStaff(player.getItemInHand(hand));
    }

    public static boolean isModifierInput(Player player) {
        return isModifierInput(player, InteractionHand.MAIN_HAND) || isModifierInput(player, InteractionHand.OFF_HAND);
    }

    // Client entry can visit either staff hand; a received packet represents exactly one hand.
    public static void run(Player player, InteractionHand hand, Runnable interaction) {
        Source previous = SOURCE.get();
        Source source = new Source(player, hand);
        SOURCE.set(source);
        try {
            interaction.run();
        } finally {
            try {
                source.finish();
            } finally {
                if (previous == null) {
                    SOURCE.remove();
                } else {
                    SOURCE.set(previous);
                }
            }
        }
    }

    public static boolean isLocalModifierUse(ItemStack stack) {
        return HELD.containsKey(stack);
    }

    private static boolean isClientSnapshot(HeldUse use, Player player, ItemStack oldStack, ItemStack newStack) {
        // The server sends a new stack object when its active modifier NBT changes.
        // Only its active copy in the original client slot belongs to the predicted use.
        return use != null && player != null && use.player.get() == player && player.level().isClientSide
                && oldStack != newStack && isStaff(newStack) && player.getUseItem() == oldStack
                && player.getUsedItemHand() == use.hand && player.getItemInHand(use.hand) == newStack
                && (use.hand != InteractionHand.MAIN_HAND || player.getInventory().selected == use.slot)
                && use.modifier != null && activeModifier(ToolStack.from(newStack)).matches(use.modifier);
    }

    static boolean acceptClientSnapshot(ItemStack oldStack, ItemStack newStack) {
        synchronized (HELD) {
            HeldUse use = HELD.get(oldStack);
            if (!isClientSnapshot(use, use != null ? use.player.get() : null, oldStack, newStack)) return false;
            HELD.remove(oldStack);
            HELD.put(newStack, use);
            return true;
        }
    }

    static void clearClientSnapshotOnStop(ItemStack oldStack, LivingEntity entity) {
        if (!(entity instanceof Player player) || !player.level().isClientSide) return;
        HeldUse use = HELD.get(oldStack);
        if (use == null) return;
        ItemStack newStack = player.getItemInHand(use.hand);
        // Key release can run before the entity tick adopts the replacement object. Only clean its marker;
        // Tinkers' stop hooks have already run once against the actual use stack.
        if (isClientSnapshot(use, player, oldStack, newStack)) clearInactive(newStack);
    }

    static boolean usesModifiers(ItemStack stack) {
        return isLocalModifierUse(stack) || activeModifier(ToolStack.from(stack)) != ModifierEntry.EMPTY;
    }

    public static boolean isModifierUse(LivingEntity entity) {
        ItemStack stack = entity.getUseItem();
        if (!stack.isEmpty()) {
            return isStaff(stack) && usesModifiers(stack);
        }
        // Forge's Start event (including Goety's cast audio) precedes storing the use stack.
        return entity instanceof Player player && isModifierInput(player);
    }

    static ModifierEntry activeModifier(ToolStack tool) {
        return GeneralInteractionModifierHook.getActiveModifier(tool);
    }

    static void forget(ItemStack stack) {
        HELD.remove(stack);
    }

    static void clearInactive(ItemStack stack) {
        if (isLocalModifierUse(stack) || activeModifier(ToolStack.from(stack)) != ModifierEntry.EMPTY) {
            GeneralInteractionModifierHook.finishUsing(ToolStack.from(stack));
            forget(stack);
        }
    }

    private record HeldUse(WeakReference<Player> player, InteractionHand hand, int slot, ModifierId modifier) {}

    private static final class Source {
        private final Player player;
        private final InteractionHand hand;
        private final ItemStack priorUse;
        private final ItemStack main;
        private final ItemStack off;

        private Source(Player player, InteractionHand hand) {
            this.player = player;
            this.hand = hand;
            this.priorUse = player.getUseItem();
            this.main = candidate(InteractionHand.MAIN_HAND);
            this.off = candidate(InteractionHand.OFF_HAND);
            if (main != null && main != priorUse) clearInactive(main);
            if (off != null && off != priorUse && off != main) clearInactive(off);
        }

        private boolean includes(InteractionHand candidate) {
            return hand == null || hand == candidate;
        }

        private ItemStack candidate(InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            return includes(hand) && isStaff(stack) ? stack : null;
        }

        private void finish() {
            ItemStack active = player.getUseItem();
            if (active != priorUse && (active == main || active == off) && player.isUsingItem()) {
                InteractionHand usedHand = player.getUsedItemHand();
                ModifierEntry entry = activeModifier(ToolStack.from(active));
                HELD.put(active, new HeldUse(new WeakReference<>(player), usedHand, player.getInventory().selected,
                        entry == ModifierEntry.EMPTY ? null : entry.getId()));
            }
            // A canceled start can leave Tinkers' marker in the stack even without a use session.
            if (main != null && main != active) clearInactive(main);
            if (off != null && off != active && off != main) clearInactive(off);
        }
    }
}
