package com.goety_tinker;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.UseAnim;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.Items;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import slimeknights.tconstruct.library.client.item.ModifiableItemClientExtension;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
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

@Mod.EventBusSubscriber(modid = GoetyTinker.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class StaffClientModels {
    // Built-in item sprites use tint layer 0. Only the separately marked masks are material-tinted.
    private static final int SHAFT_TINT = 1;
    private static final int GRIP_TINT = 2;
    private static final int CORE_TINT = 3;
    private static final String SHOW_CORE_BASE = "goety_tinker:show_core_base";

    private static volatile Map<ResourceLocation, Boolean> baseVisibility = Map.of();

    private StaffClientModels() {}

    @SubscribeEvent
    public static void registerCoreAppearance(RegisterClientReloadListenersEvent event) {
        // assets/<material namespace>/goety_tinker/staff_cores/<material path>.json
        event.registerReloadListener(new SimpleJsonResourceReloadListener(new Gson(), "goety_tinker/staff_cores") {
            @Override
            protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
                Map<ResourceLocation, Boolean> values = new HashMap<>();
                files.forEach((id, json) -> {
                    JsonElement flag = json.isJsonObject() ? json.getAsJsonObject().get("show_core_base") : null;
                    if (flag != null && flag.isJsonPrimitive() && flag.getAsJsonPrimitive().isBoolean()) {
                        values.put(id, flag.getAsBoolean());
                    }
                });
                baseVisibility = Map.copyOf(values);
            }
        });
    }

    private static boolean showBase(ItemStack stack, MaterialVariantId material) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(SHOW_CORE_BASE, Tag.TAG_BYTE)) {
            return tag.getBoolean(SHOW_CORE_BASE);
        }
        Map<ResourceLocation, Boolean> settings = baseVisibility;
        if (settings.isEmpty()) return true;
        return settings.getOrDefault(material.getLocation('/'), settings.getOrDefault(material.getId(), true));
    }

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

    // Preserve the tool's first-person arm transforms. Loose cores use the ordinary item defaults.
    static IClientItemExtensions staffExtension() {
        return new ModifiableItemClientExtension() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return HeadRenderer.INSTANCE; }

            private boolean isBlocking(ItemStack stack) {
                return stack.getItem() instanceof StaffItem
                        && StaffInteraction.activeModifier(ToolStack.from(stack)) != ModifierEntry.EMPTY
                        && stack.getUseAnimation() == UseAnim.BLOCK;
            }

            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return isBlocking(stack) ? HumanoidModel.ArmPose.BLOCK : super.getArmPose(entity, hand, stack);
            }

            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                                   float partialTick, float equipProgress, float swingProgress) {
                boolean handled = super.applyForgeHandTransform(pose, player, arm, stack, partialTick, equipProgress, swingProgress);
                // Tinkers also handles ordinary swings; only offset the hand actively blocking with this staff.
                InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                if (handled && player.isUsingItem() && player.getUseItemRemainingTicks() > 0
                        && player.getUsedItemHand() == hand && player.getUseItem() == stack && isBlocking(stack)) {
                    float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
                    pose.translate(side * -0.3125F, 0.125F, 0.0F);
                    pose.mulPose(Axis.ZP.rotationDegrees(side * 20.0F));
                }
                return handled;
            }
        };
    }

    static IClientItemExtensions coreExtension() {
        return new IClientItemExtensions() {
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() { return HeadRenderer.INSTANCE; }
        };
    }

    private enum NativeHead { SKULL, WITHER_SKULL, CRYSTAL }

    private static NativeHead nativeHead(MaterialVariantId material) {
        ResourceLocation id = material.getId();
        if (!GoetyTinker.ID.equals(id.getNamespace())) return null;
        return switch (id.getPath()) {
            case "skull" -> NativeHead.SKULL;
            case "wither_skull" -> NativeHead.WITHER_SKULL;
            case "end_crystal" -> NativeHead.CRYSTAL;
            default -> null;
        };
    }

    @Mod.EventBusSubscriber(modid = GoetyTinker.ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class CrystalAnimation {
        private static EndCrystal preview;

        private CrystalAnimation() {}

        private static EndCrystal forLevel(ClientLevel level) {
            if (preview == null || preview.level() != level) {
                preview = new EndCrystal(level, 0, 0, 0);
                preview.setShowBottom(false);
            }
            return preview;
        }

        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            // Keep the vanilla random starting phase. Advance only the animation, never the entity simulation.
            if (event.phase == TickEvent.Phase.END && preview != null && !Minecraft.getInstance().isPaused()) {
                preview.time++;
            }
        }

        @SubscribeEvent
        public static void unload(LevelEvent.Unload event) {
            if (event.getLevel() instanceof ClientLevel level && preview != null && preview.level() == level) {
                preview = null;
            }
        }
    }

    private static final class HeadRenderer extends BlockEntityWithoutLevelRenderer {
        static final HeadRenderer INSTANCE = new HeadRenderer(Minecraft.getInstance());
        private final ItemStack skull = new ItemStack(Items.SKELETON_SKULL);
        private final ItemStack wither = new ItemStack(Items.WITHER_SKELETON_SKULL);

        private HeadRenderer(Minecraft mc) {
            super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poses,
                                 MultiBufferSource buffers, int light, int overlay) {
            Minecraft mc = Minecraft.getInstance();
            var renderer = mc.getItemRenderer();
            if (!(renderer.getItemModelShaper().getItemModel(stack.getItem()) instanceof StaffModel body)) return;
            NativeHead head = nativeHead(body.material(stack));
            // ItemRenderer has already applied display transforms and shifted to the model corner.
            poses.pushPose();
            try {
                poses.translate(0.5f, 0.5f, 0.5f);
                renderer.render(stack, ItemDisplayContext.NONE, false, poses, buffers, light, overlay, body);
            } finally {
                poses.popPose();
            }
            if (head == null) return;
            poses.pushPose();
            try {
                float centerY = (body.assembled ? 27f : 8f) / 16f;
                if (head == NativeHead.CRYSTAL && mc.level != null) {
                    EndCrystal crystal = CrystalAnimation.forLevel(mc.level);
                    poses.translate(0.5f, centerY + 7f / 16f, 0.5f);
                    poses.scale(0.4f, 0.4f, 0.4f);
                    poses.translate(0f, -1f, 0f);
                    mc.getEntityRenderDispatcher().getRenderer(crystal).render(crystal, 0f, mc.getPartialTick(), poses, buffers, light);
                } else if (head != NativeHead.CRYSTAL) {
                    poses.translate(0.5f, centerY, 0.5f);
                    poses.scale(0.5f, 0.5f, 0.5f);
                    poses.translate(-0.5f, -0.25f, -0.5f);
                    renderer.getBlockEntityRenderer().renderByItem(head == NativeHead.SKULL ? skull : wither,
                            context, poses, buffers, light, overlay);
                }
            } finally {
                poses.popPose();
            }
        }
    }

    private static final class StarPass extends BakedModelWrapper<BakedModel> {
        StarPass(BakedModel original) {
            super(original);
        }

        @Override
        public List<RenderType> getRenderTypes(ItemStack stack, boolean direct) {
            List<RenderType> types = originalModel.getRenderTypes(stack, direct);
            RenderType foil = direct ? RenderType.glintDirect() : RenderType.glint();
            if (types.isEmpty() || types.contains(foil)) return types;
            List<RenderType> result = new ArrayList<>(types);
            result.add(foil);
            return result;
        }
    }

    private static final class StaffModel extends BakedModelWrapper<CompositeModel.Baked> {
        private final boolean assembled;
        private final List<BakedModel> defaultParts;
        private final BakedModel starSprite;
        private final boolean starHasFoil;
        private final ItemOverrides heads = new ItemOverrides() {
            private final BakedModel nativeModel = new BakedModelWrapper<StaffModel>(StaffModel.this) {
                @Override public boolean isCustomRenderer() { return true; }
                @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack poses, boolean left) {
                    StaffModel.this.applyTransform(context, poses, left);
                    return this;
                }
            };

            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                return useNativeHead(material(stack)) ? nativeModel : model;
            }
        };

        @Override public ItemOverrides getOverrides() { return heads; }

        private MaterialVariantId material(ItemStack stack) {
            return assembled ? staffMaterial(stack, 0) : partMaterial(stack);
        }

        private boolean useNativeHead(MaterialVariantId material) {
            NativeHead head = nativeHead(material);
            return head != null && (head != NativeHead.CRYSTAL || Minecraft.getInstance().level != null);
        }

        private StaffModel(CompositeModel.Baked original, boolean assembled) {
            super(original);
            this.assembled = assembled;
            this.defaultParts = selectParts(original.getPart("core_model"), true);
            this.starSprite = original.getPart("core_item/goety_tinker:nether_star");
            this.starHasFoil = starSprite != null && Items.NETHER_STAR.getDefaultInstance().hasFoil();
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
            if (core != null) parts.add(core);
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
            MaterialVariantId material = material(stack);
            boolean showBase = showBase(stack, material);
            BakedModel core = useNativeHead(material) ? null : findCore(material);
            List<BakedModel> parts = showBase && core == defaultParts.get(defaultParts.size() - 1)
                    ? defaultParts : selectParts(core, showBase);
            List<BakedModel> passes = new ArrayList<>(parts.size());
            for (BakedModel part : parts) {
                int start = passes.size();
                appendRenderPasses(passes, part, stack, fabulous);
                // Forge already draws foil on every pass if the host item itself has foil.
                if (part == starSprite && starHasFoil && !stack.hasFoil()) {
                    for (int i = start; i < passes.size(); i++) {
                        passes.set(i, new StarPass(passes.get(i)));
                    }
                }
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
