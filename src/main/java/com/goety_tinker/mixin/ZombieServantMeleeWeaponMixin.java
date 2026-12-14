package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.ally.undead.zombie.ZombieServant;
import com.goety_tinker.compat.ServantMeleeWeapons;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ZombieServant.class, remap = false)
public abstract class ZombieServantMeleeWeaponMixin {
    @Unique private static final String DEV = "mobInteract(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;";
    @Unique private static final String SRG = "m_6071_(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;";

    // The two instanceof checks bypass tags. Extend only their results, not the exchange or trident path.
    @Definition(id = "Sword", type = SwordItem.class)
    @Expression("? instanceof Sword")
    @ModifyExpressionValue(method = {DEV, SRG}, at = @At("MIXINEXTRAS:EXPRESSION"), require = 1, allow = 1)
    private boolean goety_tinker$offerSword(boolean original, @Local(index = 3) ItemStack offered) {
        return original || ServantMeleeWeapons.isTinkerSword(offered);
    }

    @Definition(id = "Axe", type = AxeItem.class)
    @Expression("? instanceof Axe")
    @ModifyExpressionValue(method = {DEV, SRG}, at = @At("MIXINEXTRAS:EXPRESSION"), require = 1, allow = 1)
    private boolean goety_tinker$offerAxe(boolean original, @Local(index = 3) ItemStack offered) {
        return original || ServantMeleeWeapons.isTinkerAxe(offered);
    }
}
