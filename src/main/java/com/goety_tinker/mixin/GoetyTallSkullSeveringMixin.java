package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.blocks.ModBlocks;
import com.Polarice3.Goety.common.events.ModEvents;
import com.goety_tinker.tinkering.SeveringDeathDrops;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

import java.util.function.Consumer;

@Mixin(value = ModEvents.class, remap = false)
public abstract class GoetyTallSkullSeveringMixin {
    // Only observe Goety's tall-skull table. Later listeners can remove its drops before final collection checks.
    @WrapOperation(method = "DropEvents(Lnet/minecraftforge/event/entity/living/LivingDropsEvent;)V",
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lcom/Polarice3/Goety/utils/ModLootTables;TALL_SKULL:Lnet/minecraft/resources/ResourceLocation;")),
            at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/ObjectArrayList;forEach(Ljava/util/function/Consumer;)V"),
            require = 1, allow = 1, remap = false)
    private static void goety_tinker$nativeSkull(ObjectArrayList<ItemStack> stacks, Consumer<ItemStack> nativeDrop,
            Operation<Void> original, LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        Consumer<ItemStack> observed = loot -> {
            nativeDrop.accept(loot);
            if (!victim.level().isClientSide && loot.is(ModBlocks.TALL_SKULL_ITEM.get())) {
                ((SeveringDeathDrops.Capture)victim).goety_tinker$nativeTallSkull();
            }
        };
        original.call(stacks, observed);
    }
}
