package com.goety_tinker;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.CompositeModel;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfo;
import slimeknights.tconstruct.library.client.materials.MaterialRenderInfoLoader;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.library.tools.part.MaterialItem;

@Mod.EventBusSubscriber(modid = GoetyTinker.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class StaffClientModels {
    // Built-in item sprites use tint layer 0. Only the separately marked masks are material-tinted.
    private static final int SHAFT_TINT = 1;
    private static final int GRIP_TINT = 2;
    private static final int CORE_TINT = 3;
    private static final String SHOW_CORE_BASE = "goety_tinker:show_core_base";

    private StaffClientModels() {}

    @SubscribeEvent
    public static void registerColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> switch (tint) {
            case CORE_TINT -> color(staffMaterial(stack, 0));
            case SHAFT_TINT -> color(staffMaterial(stack, 1));
            case GRIP_TINT -> color(staffMaterial(stack, 2));
            default -> -1;
        }, GoetyTinker.STAFF.get());
        event.register((stack, tint) -> tint == CORE_TINT ? color(partMaterial(stack)) : -1, GoetyTinker.STAFF_CORE.get());
        event.register((stack, tint) -> tint == SHAFT_TINT ? color(partMaterial(stack)) : -1, GoetyTinker.STAFF_SHAFT.get());
        event.register((stack, tint) -> tint == GRIP_TINT ? color(partMaterial(stack)) : -1, GoetyTinker.STAFF_GRIP.get());
    }

    private static int color(MaterialVariantId material) {
        return MaterialRenderInfoLoader.INSTANCE.getRenderInfo(material).map(MaterialRenderInfo::vertexColor).orElse(-1);
    }

    private static MaterialVariantId partMaterial(ItemStack stack) {
        return MaterialItem.getMaterialId(stack.getTag());
    }

    private static MaterialVariantId staffMaterial(ItemStack stack, int slot) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return MaterialId.UNKNOWN;
        }
        // The tool definition orders core, shaft, grip. Read only the requested slot for each tinted quad.
        String id = tag.getList(ToolStack.TAG_MATERIALS, Tag.TAG_STRING).getString(slot);
        return id.isEmpty() ? MaterialId.UNKNOWN : Objects.requireNonNullElse(MaterialVariantId.tryParse(id), MaterialId.UNKNOWN);
    }

    @SubscribeEvent
    public static void wrapStaffModels(ModelEvent.ModifyBakingResult event) {
        wrap(event, new ModelResourceLocation(GoetyTinker.STAFF.getId(), "inventory"), true);
        wrap(event, new ModelResourceLocation(GoetyTinker.STAFF_CORE.getId(), "inventory"), false);
    }

    private static void wrap(ModelEvent.ModifyBakingResult event, ModelResourceLocation id, boolean assembled) {
        event.getModels().computeIfPresent(id, (key, model) -> model instanceof CompositeModel.Baked composite
                && composite.getPart("core_model") != null ? new StaffModel(composite, assembled) : model);
    }

    private static final class StaffModel extends BakedModelWrapper<CompositeModel.Baked> {
        private final boolean assembled;
        private final List<BakedModel> defaultParts;

        private StaffModel(CompositeModel.Baked original, boolean assembled) {
            super(original);
            this.assembled = assembled;
            this.defaultParts = selectParts(original.getPart("core_model"), true);
        }

        private List<BakedModel> selectParts(BakedModel core, boolean showBase) {
            List<BakedModel> parts = new ArrayList<>(3);
            BakedModel body = originalModel.getPart("body");
            if (body != null) {
                parts.add(body);
            }
            BakedModel base = originalModel.getPart("base");
            if (showBase && base != null) {
                parts.add(base);
            }
            parts.add(core);
            return List.copyOf(parts);
        }

        private BakedModel findCore(MaterialVariantId material) {
            // Resource packs can add core_item/<material ID> or core_model/<material ID> children.
            // Each sprite definition declares its own loader; Forge caches the layer textures per loader instance.
            // Exact variants win over the material default; the original mask model is the final fallback.
            BakedModel model = findCore(material.getLocation('/').toString());
            if (model == null && material.hasVariant()) {
                model = findCore(material.getId().toString());
            }
            return model != null ? model : originalModel.getPart("core_model");
        }

        private BakedModel findCore(String key) {
            BakedModel sprite = originalModel.getPart("core_item/" + key);
            return sprite != null ? sprite : originalModel.getPart("core_model/" + key);
        }

        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
            // The wrapper must remain active after applying the composite's existing display transform.
            getTransforms().getTransform(context).apply(leftHand, poseStack);
            return this;
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            CompoundTag tag = stack.getTag();
            boolean showBase = tag == null || !tag.contains(SHOW_CORE_BASE, Tag.TAG_BYTE) || tag.getBoolean(SHOW_CORE_BASE);
            BakedModel core = findCore(assembled ? staffMaterial(stack, 0) : partMaterial(stack));
            List<BakedModel> parts = showBase && core == defaultParts.get(defaultParts.size() - 1)
                    ? defaultParts : selectParts(core, showBase);
            List<BakedModel> passes = new ArrayList<>(parts.size());
            for (BakedModel part : parts) {
                appendRenderPasses(passes, part, stack, fabulous);
            }
            return passes;
        }

        private static void appendRenderPasses(List<BakedModel> output, BakedModel model, ItemStack stack, boolean fabulous) {
            for (BakedModel pass : model.getRenderPasses(stack, fabulous)) {
                // ItemRenderer only iterates the returned list once; preserve render types of nested Forge composites.
                if (pass != model && pass instanceof CompositeModel.Baked) {
                    appendRenderPasses(output, pass, stack, fabulous);
                } else {
                    output.add(pass);
                }
            }
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random) {
            return getQuads(state, side, random, ModelData.EMPTY, null);
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, RenderType renderType) {
            // Callers without an ItemStack only see the default assembly, not all alternative heads at once.
            List<BakedQuad> quads = new ArrayList<>();
            for (BakedModel part : defaultParts) {
                quads.addAll(part.getQuads(state, side, random, data, renderType));
            }
            return quads;
        }
    }
}
