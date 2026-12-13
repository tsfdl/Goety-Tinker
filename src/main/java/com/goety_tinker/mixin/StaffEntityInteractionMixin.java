package com.goety_tinker.mixin;

import com.goety_tinker.StaffInteraction;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tools.logic.InteractionHandler;

@Mixin(value = InteractionHandler.class, remap = false)
abstract class StaffEntityInteractionMixin {
    // This pre-hook runs before Item.interactLivingEntity. Change only its held-item gate,
    // not event cancellation or the separate chestplate check. The tag also controls unrelated recipes.
    @WrapOperation(method = "beforeEntityInteract(Lnet/minecraftforge/event/entity/player/PlayerInteractEvent$EntityInteract;)V", at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/tags/TagKey;)Z", ordinal = 0),
            @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;m_204117_(Lnet/minecraft/tags/TagKey;)Z", ordinal = 0)
    }, require = 1, allow = 1)
    private static boolean goety_tinker$staffModifierInput(ItemStack stack, TagKey<Item> tag, Operation<Boolean> original,
            PlayerInteractEvent.EntityInteract event) {
        if (StaffInteraction.isStaff(stack)) {
            return StaffInteraction.isModifierInput(event.getEntity(), event.getHand()) && !ToolStack.from(stack).isBroken();
        }
        return original.call(stack, tag);
    }
}
