package com.goety_tinker;

import com.Polarice3.Goety.common.events.spell.CastingMagicEvent;
import com.Polarice3.Goety.common.events.spell.ChangeSoulEnergyEvent;
import com.Polarice3.Goety.common.events.spell.GoetyEventFactory;
import com.Polarice3.Goety.common.items.magic.DarkWand;
import com.Polarice3.Goety.utils.SEHelper;
import com.tsfdl.cryptlibrary.WandBalanceEvent;
import java.lang.StackWalker.StackFrame;
import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = GoetyTinker.ID)
public final class SpellWard {
    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    private static final Map<Player, WeakReference<MobEffectInstance>> RESERVED = new WeakHashMap<>();
    private static WeakReference<Player> client = new WeakReference<>(null);
    private static final String VERSION = "7";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GoetyTinker.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private SpellWard() {}

    private record Reservation(boolean active) {}

    static void register() {
        CHANNEL.messageBuilder(Reservation.class, 4, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((msg, buf) -> buf.writeBoolean(msg.active()))
                .decoder(buf -> new Reservation(buf.readBoolean()))
                .consumerMainThread((msg, ctx) -> ClientState.receive(msg.active())).add();
    }

    private static final class ClientState {
        static void receive(boolean active) {
            client = new WeakReference<>(active ? net.minecraft.client.Minecraft.getInstance().player : null);
        }
    }

    private static void sync(ServerPlayer player, boolean active) {
        if (player.connection != null && player.connection.isAcceptingMessages()) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Reservation(active));
        }
    }

    private enum Charge { NONE, SINGLE, HELD }

    private static boolean frame(StackFrame frame, Class<?> owner, String name) {
        return frame.getDeclaringClass() == owner && frame.getMethodName().equals(name);
    }

    private static boolean next(Iterator<StackFrame> frames, Class<?> owner, String name) {
        return frames.hasNext() && frame(frames.next(), owner, name);
    }

    private static boolean tick(StackFrame f) {
        return frame(f, DarkWand.class, "onUseTick") || frame(f, DarkWand.class, "m_5929_");
    }

    private static Charge result(StackFrame f, Iterator<StackFrame> frames) {
        if (frame(f, DarkWand.class, "canCastTouch")) return Charge.SINGLE;
        if (!frame(f, DarkWand.class, "MagicResults") || f.getMethodType().parameterCount() != 4) return Charge.NONE;
        if (!frames.hasNext()) return Charge.SINGLE;
        StackFrame caller = frames.next();
        return tick(caller) || frame(caller, DarkWand.class, "finishUsingItem")
                || frame(caller, DarkWand.class, "m_5922_") ? Charge.HELD : Charge.SINGLE;
    }

    // Loss has no reason field. Only accept the immediate publisher and debit chain, never
    // an incidental soul payment nested inside another listener or the spell's own effects.
    private static Charge charge() {
        return WALKER.walk(stream -> {
            var frames = stream.dropWhile(f -> !frame(f, EventBus.class, "post"))
                    .dropWhile(f -> frame(f, EventBus.class, "post")).iterator();
            if (!next(frames, GoetyEventFactory.class, "onSoulEnergyLoss")
                    || !next(frames, SEHelper.class, "decreaseSoulsNoDiscount")
                    || !next(frames, SEHelper.class, "decreaseSouls") || !frames.hasNext()) return Charge.NONE;
            return result(frames.next(), frames);
        });
    }

    private static boolean continuation() {
        return WALKER.walk(stream -> {
            var frames = stream.dropWhile(f -> f.getDeclaringClass() != DarkWand.class
                    || !(tick(f) || f.getMethodName().equals("MagicResults") || f.getMethodName().equals("canCastTouch")
                    || f.getMethodName().equals("use") || f.getMethodName().equals("m_7203_"))).iterator();
            if (!frames.hasNext()) return false;
            StackFrame f = frames.next();
            return tick(f) || result(f, frames) == Charge.HELD;
        });
    }

    private static MobEffectInstance ward(Player player) {
        return player.getEffect(ModEffects.SPELL_WARD.get());
    }

    private static boolean reserved(Player player, MobEffectInstance effect) {
        if (player.level().isClientSide) return client.get() == player;
        var ref = RESERVED.get(player);
        return effect != null && ref != null && ref.get() == effect;
    }

    @SubscribeEvent
    public static void balance(WandBalanceEvent.ProxySupply event) {
        Player player = event.getPlayer();
        if (event.getRequired() <= 0 || !player.isAlive()) return;
        var effect = ward(player);
        if (effect != null && (effect.getAmplifier() > 0 || !reserved(player, effect)
                || (player.isUsingItem() && continuation()))) event.allow();
    }

    private static void clearReplaced(ServerPlayer player, MobEffectInstance effect) {
        if (RESERVED.containsKey(player) && !reserved(player, effect)) {
            RESERVED.remove(player);
            sync(player, false);
        }
    }

    private static MobEffectInstance consume(ServerPlayer player, MobEffectInstance effect) {
        if (!player.removeEffect(ModEffects.SPELL_WARD.get()) || effect.getAmplifier() == 0) return null;
        var remaining = new MobEffectInstance(ModEffects.SPELL_WARD.get(), effect.getDuration(), effect.getAmplifier() - 1);
        player.addEffect(remaining);
        return remaining;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void loss(ChangeSoulEnergyEvent.Loss event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || event.getSoulChange() <= 0) return;
        var effect = ward(player);
        if (effect == null) return;
        Charge kind = charge();
        if (kind == Charge.NONE) return;
        clearReplaced(player, effect);
        var previous = RESERVED.get(player);
        if (kind == Charge.HELD && player.isUsingItem()) {
            event.setCanceled(true);
            if (previous == null) {
                RESERVED.put(player, new WeakReference<>(effect));
                sync(player, true);
            }
        } else if (previous == null || effect.getAmplifier() > 0) {
            event.setCanceled(true);
            var remaining = consume(player, effect);
            if (previous != null && RESERVED.get(player) == previous) {
                if (remaining != null && ward(player) == remaining) RESERVED.put(player, new WeakReference<>(remaining));
                else clearReplaced(player, ward(player));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void use(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof ServerPlayer player && RESERVED.containsKey(player)) clearReplaced(player, ward(player));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void casting(CastingMagicEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isAlive() || event.getSpell() == null
                || !player.isUsingItem() || player.getUseItem() != event.getUseItem() || player.getUseItem().isEmpty()) return;
        var effect = ward(player);
        clearReplaced(player, effect);
        if (effect != null) player.addEffect(new MobEffectInstance(ModEffects.SPELL_WARD.get(), 60, effect.getAmplifier()));
    }

    private static void settle(ServerPlayer player) {
        var ref = RESERVED.remove(player);
        if (ref == null) return;
        var effect = ward(player);
        if (effect != null && ref.get() == effect) consume(player, effect);
        sync(player, reserved(player, ward(player)));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST, receiveCanceled = true)
    public static void finish(VanillaGameEvent event) {
        if (event.getVanillaEvent() == GameEvent.ITEM_INTERACT_FINISH && event.getCause() instanceof ServerPlayer player
                && !player.isUsingItem()) settle(player);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) settle(player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void death(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) settle(player);
    }

    @SubscribeEvent
    public static void clonePlayer(PlayerEvent.Clone event) {
        if (!event.isWasDeath() && event.getOriginal() instanceof ServerPlayer player) settle(player);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var effect = ward(player);
        if (effect != null && WALKER.walk(stream -> {
            var frames = stream.dropWhile(f -> !frame(f, EventBus.class, "post"))
                    .dropWhile(f -> frame(f, EventBus.class, "post")).iterator();
            if (!next(frames, ForgeEventFactory.class, "firePlayerChangedDimensionEvent") || !frames.hasNext()) return false;
            StackFrame caller = frames.next();
            return frame(caller, ServerPlayer.class, "teleportTo") || frame(caller, ServerPlayer.class, "m_8999_");
        })) player.connection.send(new ClientboundUpdateMobEffectPacket(player.getId(), effect));
        sync(player, reserved(player, effect));
    }
}
