package com.goety_tinker.mixin;

import com.Polarice3.Goety.client.render.layer.HierarchicalArmor;
import com.Polarice3.Goety.client.render.layer.HierarchicalArmorLayer;
import com.goety_tinker.client.ServantArmorDisplay;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = HierarchicalArmorLayer.class, remap = false)
public abstract class HierarchicalArmorLayerMixin {
    @Shadow @Final private EntityRendererProvider.Context context;
    @Shadow @Final private RenderLayerParent<?, ?> renderer;
    @Unique private ServantArmorDisplay goety_tinker$display;

    // Goety discards non-HumanoidModel Forge models. Hide only the local slot already drawn by Tinkers.
    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = {@At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"),
                  @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;m_6844_(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;")},
            require = 4, allow = 4)
    private ItemStack goety_tinker$renderArmor(LivingEntity wearer, EquipmentSlot slot, Operation<ItemStack> original,
            @Local(argsOnly = true) PoseStack pose, @Local(argsOnly = true) MultiBufferSource buffers,
            @Local(argsOnly = true) int light) {
        ItemStack stack = original.call(wearer, slot);
        if (!ServantArmorDisplay.supports(wearer, slot, stack)
                || !(renderer.getModel() instanceof HierarchicalArmor anchors)) return stack;
        if (goety_tinker$display == null) goety_tinker$display = new ServantArmorDisplay(context);
        return goety_tinker$display.render(anchors, wearer, slot, stack, pose, buffers, light) ? ItemStack.EMPTY : stack;
    }
}
