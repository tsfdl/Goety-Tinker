package com.goety_tinker;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import slimeknights.mantle.registration.deferred.FluidDeferredRegister;

final class ModFluids {
    private static final FluidDeferredRegister FLUIDS = new FluidDeferredRegister(GoetyTinker.MOD_ID);
    private static final double MOTION_SCALE = 0.0023333333333333335;

    static {
        registerMolten("molten_unholy_bronze", MapColor.COLOR_RED, 10, 1500, 0);
        registerMolten("molten_cursed_metal", MapColor.COLOR_BLUE, 10, 1100, 0);
        registerMolten("molten_dark_metal", MapColor.COLOR_BLACK, 8, 1200, 0);
        registerMolten("molten_pale_steel", MapColor.QUARTZ, 12, 1100, 0);
        registerMolten("molten_gale_gold", MapColor.QUARTZ, 12, 800, 0);
        registerMolten("molten_animation", MapColor.COLOR_GRAY, 11, 1250, 11);
        registerMolten("molten_wind", MapColor.COLOR_YELLOW, 11, 1250, 11);
        registerMolten("molten_hunger", MapColor.COLOR_BLUE, 11, 1250, 11);
        registerMolten("molten_mystic", MapColor.COLOR_PURPLE, 11, 1250, 11);
        registerMolten("molten_ominous_orb", MapColor.COLOR_LIGHT_BLUE, 11, 1250, 11);
        registerMolten("molten_heart_of_the_night", MapColor.COLOR_GREEN, 11, 1250, 11);
        registerMolten("molten_crypt_stone", MapColor.COLOR_BLACK, 3, 1300, 3);
        registerMolten("molten_shade_stone", MapColor.DEEPSLATE, 6, 900, 6);
        registerMolten("molten_empty_focus", MapColor.COLOR_GRAY, 11, 1250, 11);
        registerMolten("molten_jade", MapColor.EMERALD, 9, 1234, 9);
        registerMolten("molten_magic_emerald", MapColor.EMERALD, 9, 1234, 9);
        registerMolten("molten_soul_emerald", MapColor.EMERALD, 9, 1234, 9);
        registerLiquid("unholy_blood", MapColor.COLOR_RED, 0, bloodProperties("unholy_blood"));
        registerLiquid("undeath_potion", MapColor.COLOR_BLACK, 0, bloodProperties("undeath_potion"));
        registerSlime("crypt_slime");
        registerSlime("wither_slime");
    }

    private static void registerMolten(String id, MapColor mapColor, int blockLight, int temperature, int typeLight) {
        FluidType.Properties properties = basicProperties(id)
                .density(2000).viscosity(10000).temperature(temperature).lightLevel(typeLight)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
                .motionScale(MOTION_SCALE).canSwim(false).canDrown(false)
                .pathType(BlockPathTypes.LAVA).adjacentPathType(null);
        registerLiquid(id, mapColor, blockLight, properties);
    }

    private static FluidType.Properties bloodProperties(String id) {
        return basicProperties(id).density(1100).viscosity(3000).temperature(300)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                .motionScale(MOTION_SCALE).canExtinguish(false).canSwim(true).canDrown(true)
                .pathType(BlockPathTypes.WATER);
    }

    private static void registerSlime(String id) {
        FluidType.Properties properties = basicProperties(id)
                .density(1600).viscosity(1600).temperature(310).motionScale(MOTION_SCALE);
        // 沿用原黏液的流动间隔；本轮仍用普通流体方块，不启用特殊效果。
        FLUIDS.register(id).tickRate(50).type(properties).block(MapColor.NONE, 0).bucket().commonTag().flowing();
    }

    private static FluidType.Properties basicProperties(String id) {
        return FluidType.Properties.create().descriptionId("fluid." + GoetyTinker.MOD_ID + "." + id);
    }

    private static void registerLiquid(String id, MapColor mapColor, int blockLight, FluidType.Properties properties) {
        FLUIDS.register(id).type(properties).block(mapColor, blockLight).bucket().commonTag().flowing();
    }

    static void register(IEventBus modBus) {
        FLUIDS.register(modBus);
    }

    private ModFluids() {}
}
