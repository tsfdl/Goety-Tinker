package com.goety_tinker.mixin;

import com.goety_tinker.StaffInteraction;
import com.goety_tinker.StaffKeys;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
abstract class StaffInputMixin {
    @Shadow(aliases = "m_91277_", remap = false)
    private void startUseItem() { throw new AssertionError(); }

    // Explicit official/SRG names match the fixed Forge baseline without an extra reference mapper.
    // Run after vanilla hotbar handling; input events cannot invoke this private right-click dispatcher.
    @Inject(method = {"handleKeybinds()V", "m_91279_()V"}, at = @At("TAIL"), require = 1, allow = 1)
    private void goety_tinker$startStaffInteraction(CallbackInfo ci) {
        if (!StaffKeys.consumePress()) return;
        Minecraft minecraft = (Minecraft) (Object) this;
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gameMode == null || minecraft.screen != null || minecraft.getOverlay() != null
                || !minecraft.isWindowActive() || player.isSpectator() || player.isUsingItem()) {
            return;
        }
        if (StaffInteraction.isStaff(player.getMainHandItem()) || StaffInteraction.isStaff(player.getOffhandItem())) {
            StaffInteraction.run(player, null, this::startUseItem);
        }
    }

    // Canceling Forge's click event stops the entire use; filter hands before that event instead.
    @ModifyExpressionValue(method = {"startUseItem()V", "m_91277_()V"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/InteractionHand;values()[Lnet/minecraft/world/InteractionHand;"), require = 1, allow = 1)
    private InteractionHand[] goety_tinker$staffHands(InteractionHand[] original) {
        LocalPlayer player = ((Minecraft) (Object) this).player;
        if (!StaffInteraction.isModifierInput(player)) return original;
        boolean main = StaffInteraction.isModifierInput(player, InteractionHand.MAIN_HAND);
        boolean off = StaffInteraction.isModifierInput(player, InteractionHand.OFF_HAND);
        return main && off ? original : new InteractionHand[] {main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND};
    }

    // The third isDown call is the active-use release test, not the idle right-click repeat test.
    // Keep the normal release path and change only which key holds this local modifier use.
    @ModifyExpressionValue(method = {"handleKeybinds()V", "m_91279_()V"}, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z", ordinal = 2),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;m_90857_()Z", ordinal = 2)
    }, require = 1, allow = 1)
    private boolean goety_tinker$modifierHoldKey(boolean rightDown) {
        LocalPlayer player = ((Minecraft) (Object) this).player;
        return player != null && StaffInteraction.isLocalModifierUse(player.getUseItem()) ? StaffKeys.ABILITY.isDown() : rightDown;
    }
}
