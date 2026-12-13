package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.events.ItemEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import slimeknights.tconstruct.tools.TinkerTools;

@Mixin(value = ItemEvents.class, remap = false)
abstract class TwoHandedAttackSpeedMixin {
    // Goety exposes tags for gloves, not for the empty-offhand bonuses. Extend only
    // the two final eligibility flags, leaving its glove checks and modifier lifecycle intact.
    @ModifyVariable(method = "PlayerTick(Lnet/minecraftforge/event/TickEvent$PlayerTickEvent;)V",
            at = @At("LOAD"), name = "flag0", require = 1, allow = 1)
    private static boolean goety_tinker$twoHandedScythe(boolean original, TickEvent.PlayerTickEvent event) {
        Player player = event.player;
        return original || (!player.level().isClientSide && player.getOffhandItem().isEmpty()
                && player.getMainHandItem().is(TinkerTools.scythe.get()));
    }

    @ModifyVariable(method = "PlayerTick(Lnet/minecraftforge/event/TickEvent$PlayerTickEvent;)V",
            at = @At("LOAD"), name = "flag1", require = 1, allow = 1)
    private static boolean goety_tinker$twoHandedHammer(boolean original, TickEvent.PlayerTickEvent event) {
        if (original) {
            return true;
        }
        Player player = event.player;
        if (player.level().isClientSide || !player.getOffhandItem().isEmpty()) {
            return false;
        }
        Item held = player.getMainHandItem().getItem();
        return held == TinkerTools.sledgeHammer.get() || held == TinkerTools.veinHammer.get();
    }
}
