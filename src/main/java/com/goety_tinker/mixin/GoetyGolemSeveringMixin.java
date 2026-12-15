package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.hostile.illagers.HostileRedstoneGolem;
import com.goety_tinker.tinkering.SeveringDeathDrops;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = HostileRedstoneGolem.class, remap = false)
public abstract class GoetyGolemSeveringMixin {
    // The native skull is spawned after LivingDropsEvent. Observe that branch without replacing the call.
    @Inject(method = {"tickDeath()V", "m_6153_()V"}, at = {
            @At(value = "INVOKE", target = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;", shift = At.Shift.AFTER),
            @At(value = "INVOKE", target = "m_19983_(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/entity/item/ItemEntity;", shift = At.Shift.AFTER)
    }, require = 1, allow = 1)
    private void goety_tinker$nativeGolemHead(CallbackInfo ci) {
        SeveringDeathDrops.clear((LivingEntity)(Object)this);
    }

    // Only the removal branch has seen the final native decision. No separate ticking task.
    @Inject(method = {"tickDeath()V", "m_6153_()V"}, at = {
            @At(value = "INVOKE", target = "remove(Lnet/minecraft/world/entity/Entity$RemovalReason;)V"),
            @At(value = "INVOKE", target = "m_142687_(Lnet/minecraft/world/entity/Entity$RemovalReason;)V")
    }, require = 1, allow = 1)
    private void goety_tinker$finishGolem(CallbackInfo ci) {
        SeveringDeathDrops.finishGolem((LivingEntity)(Object)this);
    }
}
