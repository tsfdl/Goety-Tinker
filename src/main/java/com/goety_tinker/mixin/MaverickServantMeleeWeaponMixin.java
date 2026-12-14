package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.illager.cultist.MaverickServant;
import com.goety_tinker.compat.ServantMeleeWeapons;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MaverickServant.class, remap = false)
public abstract class MaverickServantMeleeWeaponMixin {
    // Interaction does not delegate to isMainWeapon. Neither class test consults sword tags.
    @Definition(id = "Sword", type = SwordItem.class)
    @Expression("? instanceof Sword")
    @ModifyExpressionValue(method = {"mobInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;",
            "m_6071_(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"},
            at = @At("MIXINEXTRAS:EXPRESSION"), require = 1, allow = 1)
    private boolean goety_tinker$offerSword(boolean original, @Local(index = 3) ItemStack offered) {
        return original || ServantMeleeWeapons.isTinkerSword(offered);
    }

    @Definition(id = "Sword", type = SwordItem.class)
    @Expression("? instanceof Sword")
    @ModifyExpressionValue(method = "isMainWeapon(Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("MIXINEXTRAS:EXPRESSION"), require = 1, allow = 1)
    private boolean goety_tinker$recognizeSword(boolean original, ItemStack candidate) {
        return original || ServantMeleeWeapons.isTinkerSword(candidate);
    }
}
