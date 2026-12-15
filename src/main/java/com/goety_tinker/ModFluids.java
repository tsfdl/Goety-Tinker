package com.goety_tinker;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import slimeknights.mantle.registration.RegistrationHelper;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.function.Supplier;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import slimeknights.mantle.registration.deferred.FluidDeferredRegister;

final class ModFluids {
    private static final FluidDeferredRegister FLUIDS = new FluidDeferredRegister(GoetyTinker.ID);
    private static final double MOTION_SCALE = 0.0023333333333333335;

    static {
        molten("unholy_bronze", MapColor.COLOR_RED, 10, 1500, false);
        molten("cursed_metal", MapColor.COLOR_BLUE, 10, 1100, false);
        molten("dark_metal", MapColor.COLOR_BLACK, 8, 1200, false);
        molten("pale_steel", MapColor.QUARTZ, 12, 1100, false);
        molten("gale_gold", MapColor.QUARTZ, 12, 800, false);
        molten("animation", MapColor.COLOR_GRAY, 11, 1250, true);
        molten("wind", MapColor.COLOR_YELLOW, 11, 1250, true);
        molten("hunger", MapColor.COLOR_BLUE, 11, 1250, true);
        molten("mystic", MapColor.COLOR_PURPLE, 11, 1250, true);
        molten("ominous_orb", MapColor.COLOR_LIGHT_BLUE, 11, 1250, true);
        molten("heart_of_the_night", MapColor.COLOR_GREEN, 11, 1250, true);
        molten("crypt_stone", MapColor.COLOR_BLACK, 3, 1300, true);
        molten("shade_stone", MapColor.DEEPSLATE, 6, 900, true);
        molten("empty_focus", MapColor.COLOR_GRAY, 11, 1250, true);
        molten("jade", MapColor.EMERALD, 9, 1234, true);
        molten("magic_emerald", MapColor.EMERALD, 9, 1234, true);
        molten("soul_emerald", MapColor.EMERALD, 9, 1234, true);
        cold("unholy_blood", MapColor.COLOR_RED);
        // 只让放置的源和流动方块发光；桶的附魔闪光与环境亮度无关。
        FLUIDS.register("pure_unholy_blood").type(coldProperties("pure_unholy_blood"))
                .block(MapColor.COLOR_RED, 8)
                .bucket(fluid -> new BucketItem(fluid, RegistrationHelper.BUCKET_PROPS) {
                    @Override
                    public boolean isFoil(ItemStack stack) {
                        return true;
                    }

                    // Forge 只为精确的 BucketItem 自动提供容器能力，闪光桶子类需自行接回。
                    @Override
                    public net.minecraftforge.common.capabilities.ICapabilityProvider initCapabilities(
                            ItemStack stack, net.minecraft.nbt.CompoundTag nbt) {
                        return new net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper(stack);
                    }
                }).commonTag().flowing();
        cold("undeath_potion", MapColor.COLOR_BLACK);
        slime("crypt_slime", MapColor.COLOR_LIGHT_GRAY);
        slime("wither_slime", MapColor.COLOR_BLACK);
    }

    private ModFluids() {}

    static void register(IEventBus bus) {
        FLUIDS.register(bus);
    }

    private static void molten(String name, MapColor mapColor, int blockLight, int temperature, boolean glowingType) {
        String id = "molten_" + name;
        FluidType.Properties properties = properties(id).density(2000).viscosity(10000).temperature(temperature)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
                .canSwim(false).canDrown(false).pathType(BlockPathTypes.LAVA).adjacentPathType(null);
        // The fluid type and its placed block have separate light settings.
        if (glowingType) {
            properties.lightLevel(blockLight);
        }
        Supplier<MobEffect> effect = switch (name) {
            case "heart_of_the_night" -> ModEffects.SUNLIGHT_REFUSAL;
            case "mystic" -> ModEffects.MYSTIC_POWER;
            case "magic_emerald" -> ModEffects.SOUL_GATHERING;
            default -> null;
        };
        if (effect == null) {
            add(id, properties, mapColor, blockLight).flowing();
            return;
        }
        FLUIDS.register(id).type(properties).block(fluid ->
                new LiquidBlock(fluid, FluidDeferredRegister.createProperties(mapColor, blockLight)) {
                    @Override
                    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
                        super.entityInside(state, level, pos, entity);
                        if (!level.isClientSide && entity instanceof LivingEntity living
                                && living.getFluidTypeHeight(getFluid().getFluidType()) > 0) {
                            if (effect == ModEffects.SUNLIGHT_REFUSAL) {
                                HeartOfNightFluidEffect.grant(living, 60);
                            } else {
                                living.addEffect(new MobEffectInstance(effect.get(), 60));
                            }
                        }
                    }
                }).bucket().commonTag().flowing();
    }

    private static void cold(String id, MapColor mapColor) {
        add(id, coldProperties(id), mapColor, 0).flowing();
    }

    private static FluidType.Properties coldProperties(String id) {
        return waterSounds(id).density(1100).viscosity(3000).temperature(300)
                .canExtinguish(false).canSwim(true).canDrown(true).pathType(BlockPathTypes.WATER);
    }

    private static void slime(String id, MapColor mapColor) {
        add(id, waterSounds(id).density(1600).viscosity(1600).temperature(310).canExtinguish(true),
                mapColor, 0).tickRate(50).flowing();
    }

    private static FluidType.Properties properties(String id) {
        return FluidType.Properties.create().descriptionId("fluid." + GoetyTinker.ID + "." + id).motionScale(MOTION_SCALE);
    }

    private static FluidType.Properties waterSounds(String id) {
        return properties(id).sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY);
    }

    private static FluidDeferredRegister.Builder add(String id, FluidType.Properties properties, MapColor mapColor, int light) {
        return FLUIDS.register(id).type(properties).block(mapColor, light).bucket().commonTag();
    }
}
