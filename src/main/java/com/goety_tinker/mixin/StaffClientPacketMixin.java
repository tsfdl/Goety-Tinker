package com.goety_tinker.mixin;

import com.goety_tinker.StaffInteractionNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = ClientPacketListener.class, remap = false)
abstract class StaffClientPacketMixin {
    // All three vanilla packet types converge here after carried-slot synchronization.
    // There is no public per-packet send event that can preserve that order and prediction.
    @ModifyVariable(method = {"send(Lnet/minecraft/network/protocol/Packet;)V", "m_104955_(Lnet/minecraft/network/protocol/Packet;)V"},
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1, allow = 1)
    private Packet<?> goety_tinker$markStaffInteraction(Packet<?> packet) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.getConnection() == (Object) this ? StaffInteractionNetwork.wrap(minecraft.player, packet) : packet;
    }
}
