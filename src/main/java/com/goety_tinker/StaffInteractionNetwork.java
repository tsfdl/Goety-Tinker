package com.goety_tinker;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class StaffInteractionNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GoetyTinker.ID, "staff_interaction"), () -> PROTOCOL,
            PROTOCOL::equals, PROTOCOL::equals);

    private StaffInteractionNetwork() {}

    static void register() {
        CHANNEL.messageBuilder(Request.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(Request::encode).decoder(Request::decode).consumerNetworkThread(Request::receive).add();
    }

    public static Packet<?> wrap(Player player, Packet<?> packet) {
        if (StaffInteraction.isModifierInput(player)) {
            Request request = Request.from(packet);
            if (request != null && StaffInteraction.isModifierInput(player, request.hand)) {
                // Replace just this packet; slot/position packets and ordinary release keep their original order.
                return CHANNEL.toVanillaPacket(request, NetworkDirection.PLAY_TO_SERVER);
            }
        }
        return packet;
    }

    private record Request(Packet<ServerGamePacketListener> packet, InteractionHand hand, int kind) {
        private static Request from(Packet<?> packet) {
            if (packet instanceof ServerboundUseItemPacket use) {
                return new Request(use, use.getHand(), 0);
            }
            if (packet instanceof ServerboundUseItemOnPacket useOn) {
                return new Request(useOn, useOn.getHand(), 1);
            }
            if (packet instanceof ServerboundInteractPacket interact) {
                InteractHand action = new InteractHand();
                interact.dispatch(action);
                if (action.hand != null) {
                    return new Request(interact, action.hand, 2);
                }
            }
            return null;
        }

        private void encode(FriendlyByteBuf buffer) {
            buffer.writeByte(kind);
            packet.write(buffer);
        }

        private static Request decode(FriendlyByteBuf buffer) {
            Request request = switch (buffer.readUnsignedByte()) {
                case 0 -> from(new ServerboundUseItemPacket(buffer));
                case 1 -> from(new ServerboundUseItemOnPacket(buffer));
                case 2 -> from(new ServerboundInteractPacket(buffer));
                default -> throw new IllegalArgumentException("Unknown staff interaction packet");
            };
            if (request == null || buffer.isReadable()) {
                throw new IllegalArgumentException("Invalid staff interaction packet");
            }
            return request;
        }

        private void receive(Supplier<NetworkEvent.Context> supplied) {
            NetworkEvent.Context context = supplied.get();
            ServerPlayer player = context.getSender();
            if (player != null) {
                ServerGamePacketListenerImpl listener = player.connection;
                // Enqueued on the same server loop as ordinary packets from this connection.
                context.enqueueWork(() -> handle(player, listener));
            }
            context.setPacketHandled(true);
        }

        private void handle(ServerPlayer player, ServerGamePacketListenerImpl listener) {
            if (player.connection != listener || listener.player != player || !listener.isAcceptingMessages()) {
                return;
            }
            if (!StaffInteraction.isStaff(player.getItemInHand(hand))) {
                // The hand no longer contains a staff. Do not activate another item, but retire the prediction.
                if (packet instanceof ServerboundUseItemPacket use) listener.ackBlockChangesUpTo(use.getSequence());
                if (packet instanceof ServerboundUseItemOnPacket useOn) listener.ackBlockChangesUpTo(useOn.getSequence());
                return;
            }
            StaffInteraction.run(player, hand, () -> packet.handle(listener));
        }
    }

    private static final class InteractHand implements ServerboundInteractPacket.Handler {
        private InteractionHand hand;

        @Override public void onInteraction(InteractionHand hand) { this.hand = hand; }
        @Override public void onInteraction(InteractionHand hand, Vec3 hit) { this.hand = hand; }
        @Override public void onAttack() {}
    }
}
