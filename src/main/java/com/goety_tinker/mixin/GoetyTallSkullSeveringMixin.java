package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.blocks.ModBlocks;
import com.Polarice3.Goety.common.events.ModEvents;
import com.goety_tinker.tinkering.SeveringDeathDrops;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ModEvents.class, remap = false)
public abstract class GoetyTallSkullSeveringMixin {
    // Goety 2.5.61.1 DropEvents: another listener can remove the skull before the final collection is checked.
    @Inject(method = "lambda$DropEvents$46(Lnet/minecraftforge/event/entity/living/LivingDropsEvent;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("RETURN"), require = 1, allow = 1)
    private static void goety_tinker$nativeSkull(LivingDropsEvent event, LivingEntity victim, ItemStack loot, CallbackInfo ci) {
        if (!victim.level().isClientSide && loot.is(ModBlocks.TALL_SKULL_ITEM.get())) {
            ((SeveringDeathDrops.Capture)victim).goety_tinker$nativeTallSkull();
        }
    }
}
