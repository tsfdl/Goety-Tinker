package com.goety_tinker.mixin;

import com.goety_tinker.StaffItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;

@Mixin(value = ToolAttackUtil.class, remap = false)
abstract class StaffMeleeWearMixin {
    // The generic durability hook cannot distinguish this melee cost from other unmarked costs.
    // Wrap only the ordinary melee call; the separate projectile wear path remains native.
    @WrapOperation(
            method = "performAttack(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;Lslimeknights/tconstruct/library/tools/context/ToolAttackContext;)Z",
            at = @At(value = "INVOKE", target = "Lslimeknights/tconstruct/library/tools/helper/ToolDamageUtil;damageAnimated(Lslimeknights/tconstruct/library/tools/nbt/IToolStackView;ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)Z"),
            require = 1, allow = 1)
    private static boolean goety_tinker$skipStaffMeleeWear(IToolStackView tool, int amount,
            LivingEntity attacker, EquipmentSlot slot, Operation<Boolean> original) {
        return !(tool.getItem() instanceof StaffItem) && original.call(tool, amount, attacker, slot);
    }
}
