package com.goety_tinker;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GoetyTinker.ID, value = Dist.CLIENT)
public final class StaffKeys {
    public static final KeyMapping ABILITY = new KeyMapping("key.goety_tinker.staff_ability",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_R, "key.categories.goety_tinker");
    private static boolean pressed;

    private StaffKeys() {}

    public static boolean consumePress() {
        boolean result = pressed;
        pressed = false;
        return result;
    }

    private static void press(int action, InputConstants.Key key) {
        Minecraft minecraft = Minecraft.getInstance();
        if (action == InputConstants.PRESS && minecraft.player != null && minecraft.screen == null
                && minecraft.getOverlay() == null && minecraft.isWindowActive() && ABILITY.isActiveAndMatches(key)) {
            pressed = true;
        }
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        press(event.getAction(), InputConstants.getKey(event.getKey(), event.getScanCode()));
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseButton.Post event) {
        press(event.getAction(), InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
    }

    @SubscribeEvent
    public static void afterClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            // Don't carry an unhandled press out of a screen or accumulate native click/repeat counts.
            pressed = false;
            while (ABILITY.consumeClick()) { }
        }
    }

    @Mod.EventBusSubscriber(modid = GoetyTinker.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            event.register(ABILITY);
        }
    }
}
