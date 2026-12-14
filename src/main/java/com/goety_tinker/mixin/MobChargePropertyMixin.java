package com.goety_tinker.mixin;

import com.goety_tinker.client.MobDrawProgress;
import com.goety_tinker.compat.ServantCrossbow;
import com.goety_tinker.tinkering.MobLongbow;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.item.ItemPropertyFunction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.library.client.model.TinkerItemProperties;

// Tinkers' CHARGE returns zero for missing draw time. Decorate its registration, not the global registry.
@Mixin(value = TinkerItemProperties.class, remap = false)
abstract class MobChargePropertyMixin {
    @ModifyExpressionValue(method = "registerToolProperties(Lnet/minecraft/world/level/ItemLike;)V",
        at = @At(value = "FIELD", target = "Lslimeknights/tconstruct/library/client/model/TinkerItemProperties;CHARGE:Lnet/minecraft/client/renderer/item/ItemPropertyFunction;"),
        require = 1, allow = 1)
    private static ItemPropertyFunction goety_tinker$charge(ItemPropertyFunction original, ItemLike tool) {
        Item item = tool.asItem();
        return MobLongbow.isLongbow(item) || ServantCrossbow.isCrossbow(item)
            ? MobDrawProgress.withFallback(original) : original;
    }
}
