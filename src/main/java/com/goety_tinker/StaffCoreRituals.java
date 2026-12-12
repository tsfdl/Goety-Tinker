package com.goety_tinker;

import com.Polarice3.Goety.api.ritual.IRitualType;
import com.Polarice3.Goety.api.ritual.RitualType;
import com.Polarice3.Goety.common.blocks.entities.DarkAltarBlockEntity;
import com.Polarice3.Goety.common.blocks.entities.RitualBlockEntity;
import com.Polarice3.Goety.common.crafting.RitualRecipe;
import com.Polarice3.Goety.common.ritual.ModRitualFactory;
import com.Polarice3.Goety.common.ritual.ModRituals;
import com.Polarice3.Goety.common.ritual.Ritual;
import com.Polarice3.Goety.common.ritual.RitualRequirements;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.util.RetexturedHelper;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.definition.MaterialVariantId;
import slimeknights.tconstruct.library.recipe.material.MaterialRecipeCache;
import slimeknights.tconstruct.library.tools.part.IMaterialItem;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;
import slimeknights.tconstruct.smeltery.block.AbstractCastingBlock;
import slimeknights.tconstruct.smeltery.block.controller.HeatingControllerBlock;
import slimeknights.tconstruct.smeltery.block.controller.TinyMultiblockControllerBlock;
import slimeknights.tconstruct.tables.TinkerTables;

import java.util.function.Predicate;

final class StaffCoreRituals {
    private static final DeferredRegister<ModRitualFactory> FACTORIES =
            DeferredRegister.create(ModRituals.RITUALS.getRegistryKey(), GoetyTinker.ID);

    private StaffCoreRituals() {}

    static void register(IEventBus bus) {
        FACTORIES.register("tinkering_core", () -> new ModRitualFactory(CoreRitual::new));
        FACTORIES.register(bus);
        TinkeringStructure structure = new TinkeringStructure();
        RitualType.addRitualType(structure.getName(), structure);
    }

    private static final class CoreRitual extends Ritual {
        private CoreRitual(RitualRecipe recipe) {
            super(recipe);
        }

        @Override
        public void finish(Level level, BlockPos pos, DarkAltarBlockEntity altar, Player caster, ItemStack base) {
            super.finish(level, pos, altar, caster, base);
            if (altar.consumedIngredients.isEmpty()) {
                return;
            }

            // Use the offering removed by Goety, not the current contents of the pedestal.
            MaterialVariantId material = MaterialRecipeCache.getMaterial(altar.consumedIngredients.get(0));
            ToolPartItem core = GoetyTinker.STAFF_CORE.get();
            if (!core.canUseMaterial(material.getId())) {
                return;
            }

            ItemStack result = core.withMaterial(material);
            base.shrink(1);
            result.onCraftedBy(level, caster, 1);
            // Like Goety crafting rituals, insert without replacing a remaining activation stack.
            altar.itemStackHandler.ifPresent(handler -> handler.insertItem(0, result, false));
        }
    }

    private static final class TinkeringStructure implements IRitualType {
        @Override
        public String getName() {
            return "tinkering";
        }

        @Override
        public ItemStack getJeiIcon() {
            IMaterialItem anvil = (IMaterialItem) TinkerTables.tinkersAnvil.get().asItem();
            ItemStack icon = anvil.withMaterialForDisplay(new MaterialId("tconstruct", "rose_gold"));
            return RetexturedHelper.setTexture(icon, "tconstruct:rose_gold_block");
        }

        @Override
        public boolean getRequirement(RitualBlockEntity altar, @Nullable Player player, BlockPos pos, Level level) {
            // Reading this field during registration would initialize Goety's ritual config too early.
            int range = RitualRequirements.RANGE;
            BlockPos min = pos.offset(-range, -range, -range);
            BlockPos max = pos.offset(range, range, range);
            return require(level, min, max, player, "no_casting", state -> state.getBlock() instanceof AbstractCastingBlock)
                    && require(level, min, max, player, "no_anvil", state -> state.is(TinkerTables.tinkersAnvil.get())
                            || state.is(TinkerTables.scorchedAnvil.get()))
                    && require(level, min, max, player, "no_controller",
                            state -> state.getBlock() instanceof TinyMultiblockControllerBlock
                                    || state.getBlock() instanceof HeatingControllerBlock)
                    && require(level, min, max, player, "no_part_builder",
                            state -> state.getBlock().getDescriptionId().contains("part_builder"));
        }

        private static boolean require(Level level, BlockPos min, BlockPos max, @Nullable Player player,
                                       String message, Predicate<BlockState> match) {
            for (BlockPos pos : BlockPos.betweenClosed(min, max)) {
                if (match.test(level.getBlockState(pos))) {
                    return true;
                }
            }
            if (player != null) {
                player.displayClientMessage(Component.translatable("info.goety_tinker.ritual." + message), true);
            }
            return false;
        }

        @Override
        public void onFinishRitual(Level level, BlockPos pos, DarkAltarBlockEntity altar, Player caster,
                                   ItemStack base) {
            if (!(level instanceof ServerLevel server)) {
                return;
            }
            level.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1.0F,
                    level.getRandom().nextFloat() * 0.4F + 0.8F);
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.6F, 1.0F);
            Vec3 center = pos.getCenter();
            for (int i = 0; i < 20; i++) {
                double angle = level.getRandom().nextDouble() * 2.0 * Math.PI;
                double radius = level.getRandom().nextDouble() * 1.5;
                server.sendParticles(ParticleTypes.SMOKE, center.x + Math.cos(angle) * radius, center.y + 0.4,
                        center.z + Math.sin(angle) * radius, 1, 0.0, 0.05, 0.0, 0.02);
            }
        }
    }
}
