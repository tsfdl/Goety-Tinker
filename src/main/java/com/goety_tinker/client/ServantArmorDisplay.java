package com.goety_tinker.client;

import com.Polarice3.Goety.api.entities.ally.IServant;
import com.Polarice3.Goety.client.render.layer.HierarchicalArmor;
import com.Polarice3.Goety.common.entities.ally.illager.AbstractIllagerServant;
import com.Polarice3.Goety.common.entities.ally.undead.bound.AbstractBoundIllager;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.ForgeHooksClient;
import slimeknights.tconstruct.library.client.armor.AbstractArmorModel;
import slimeknights.tconstruct.library.client.armor.MultilayerArmorModel;
import slimeknights.tconstruct.library.tools.item.armor.MultilayerArmorItem;
import slimeknights.tconstruct.tools.client.SlimeskullArmorModel;
import slimeknights.tconstruct.tools.item.SlimeskullItem;

/** Per-layer geometry only. Materials and texture passes belong to Tinkers. */
public final class ServantArmorDisplay {
    private final PartsModel inner;
    private final PartsModel outer;

    public ServantArmorDisplay(EntityRendererProvider.Context context) {
        inner = new PartsModel(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
        outer = new PartsModel(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
    }

    public static boolean supports(LivingEntity wearer, EquipmentSlot slot, ItemStack stack) {
        if (!(stack.getItem() instanceof ArmorItem armor)
                || !(armor instanceof MultilayerArmorItem || armor instanceof SlimeskullItem)) return false;
        if (!(wearer instanceof AbstractIllagerServant || wearer instanceof AbstractBoundIllager)) return false;
        if (!(wearer instanceof IServant servant) || !servant.canWearArmor() || !servant.canWearArmorSlot(slot)) return false;
        return slot == EquipmentSlot.HEAD ? stack.canEquip(slot, wearer) : armor.getEquipmentSlot() == slot;
    }

    public boolean render(HierarchicalArmor anchors, LivingEntity wearer, EquipmentSlot slot, ItemStack stack,
                          PoseStack pose, MultiBufferSource buffers, int light) {
        PartsModel base = slot == EquipmentSlot.LEGS ? inner : outer;
        Model armor = ForgeHooksClient.getArmorModel(wearer, stack, slot, base);
        boolean skull = armor == SlimeskullArmorModel.INSTANCE;
        if (!skull && armor != MultilayerArmorModel.INSTANCE) return false;

        Iterable<ModelPart> center = switch (slot) {
            case HEAD -> anchors.headPartArmors();
            case CHEST, LEGS -> anchors.bodyPartArmors();
            default -> List.of();
        };
        Iterable<ModelPart> right = switch (slot) {
            case CHEST -> anchors.rightHandArmors();
            case LEGS, FEET -> anchors.rightLegPartArmors();
            default -> List.of();
        };
        Iterable<ModelPart> left = switch (slot) {
            case CHEST -> anchors.leftHandArmors();
            case LEGS, FEET -> anchors.leftLegPartArmors();
            default -> List.of();
        };
        var centers = center.iterator();
        ModelPart primary = centers.hasNext() ? centers.next() : null;
        if (primary == null && (skull || (!right.iterator().hasNext() && !left.iterator().hasNext()))) return false;

        DrawBuffers drawing = new DrawBuffers(buffers);
        MultiBufferSource previous = AbstractArmorModel.buffer;
        Attachment previousParts = base.parts;
        // Wings need the chest transform, but the arms and torso each start at the original root.
        PoseStack.Pose chestRoot = slot == EquipmentSlot.CHEST && primary != null ? pose.last() : null;
        pose.pushPose();
        try {
            if (skull) anchors.translateToHead(primary, pose);
            else if (chestRoot != null) anchors.translateToChest(primary, pose);
            base.parts = new Attachment(anchors, slot, center, right, left, skull, chestRoot);
            AbstractArmorModel.buffer = drawing;
            // These two Tinkers models choose their own consumer for every texture pass.
            armor.renderToBuffer(pose, null, light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
            return drawing.requested;
        } finally {
            AbstractArmorModel.buffer = previous;
            base.parts = previousParts;
            pose.popPose();
        }
    }

    private static final class DrawBuffers implements MultiBufferSource {
        private final MultiBufferSource delegate;
        private boolean requested;

        DrawBuffers(MultiBufferSource delegate) { this.delegate = delegate; }

        @Override public VertexConsumer getBuffer(RenderType type) {
            requested = true;
            return delegate.getBuffer(type);
        }
    }

    private record Attachment(HierarchicalArmor anchors, EquipmentSlot slot, Iterable<ModelPart> center,
                              Iterable<ModelPart> right, Iterable<ModelPart> left, boolean skull, PoseStack.Pose chestRoot) {}

    private enum Anchor { HEAD, CHEST, ARM, LEG }

    private static final class PartsModel extends HumanoidModel<LivingEntity> {
        private Attachment parts;

        PartsModel(ModelPart root) {
            super(root);
            for (ModelPart part : List.of(body, rightArm, leftArm, rightLeg, leftLeg)) part.setPos(0, 0, 0);
            young = false;
        }

        @Override public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay,
                                             float red, float green, float blue, float alpha) {
            Attachment a = parts;
            if (a == null) return;
            switch (a.slot) {
                case HEAD -> {
                    if (a.skull) {
                        head.render(pose, vertices, light, overlay, red, green, blue, alpha);
                        hat.render(pose, vertices, light, overlay, red, green, blue, alpha);
                    } else draw(a, a.center, Anchor.HEAD, head, pose, vertices, light, overlay, red, green, blue, alpha);
                }
                case CHEST -> {
                    draw(a, a.right, Anchor.ARM, rightArm, pose, vertices, light, overlay, red, green, blue, alpha);
                    draw(a, a.left, Anchor.ARM, leftArm, pose, vertices, light, overlay, red, green, blue, alpha);
                    draw(a, a.center, Anchor.CHEST, body, pose, vertices, light, overlay, red, green, blue, alpha);
                }
                case LEGS, FEET -> {
                    draw(a, a.right, Anchor.LEG, rightLeg, pose, vertices, light, overlay, red, green, blue, alpha);
                    draw(a, a.left, Anchor.LEG, leftLeg, pose, vertices, light, overlay, red, green, blue, alpha);
                    if (a.slot == EquipmentSlot.LEGS) {
                        draw(a, a.center, Anchor.CHEST, body, pose, vertices, light, overlay, red, green, blue, alpha);
                    }
                }
            }
        }

        private void draw(Attachment a, Iterable<ModelPart> targets, Anchor kind, ModelPart part,
                          PoseStack pose, VertexConsumer vertices, int light, int overlay,
                          float red, float green, float blue, float alpha) {
            for (ModelPart target : targets) {
                pose.pushPose();
                try {
                    if (a.chestRoot != null) {
                        pose.last().pose().set(a.chestRoot.pose());
                        pose.last().normal().set(a.chestRoot.normal());
                    }
                    switch (kind) {
                        case HEAD -> {
                            a.anchors.translateToHead(target, pose);
                            pose.translate(0, -0.125, 0);
                        }
                        case CHEST -> a.anchors.translateToChest(target, pose);
                        case ARM -> a.anchors.translateToArms(target, pose);
                        case LEG -> a.anchors.translateToLeg(target, pose);
                    }
                    part.render(pose, vertices, light, overlay, red, green, blue, alpha);
                    if (kind == Anchor.HEAD) hat.render(pose, vertices, light, overlay, red, green, blue, alpha);
                } finally {
                    pose.popPose();
                }
            }
        }
    }
}
