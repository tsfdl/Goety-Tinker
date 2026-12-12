package com.goety_tinker;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(GoetyTinker.MOD_ID)
public final class GoetyTinker {
    public static final String MOD_ID = "goety_tinker";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Item> STAFF = ITEMS.register("staff", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> STAFF_CORE = ITEMS.register("staff_core", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STAFF_SHAFT = ITEMS.register("staff_shaft", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STAFF_GRIP = ITEMS.register("staff_grip", () -> new Item(new Item.Properties()));

    static {
        ITEMS.register("staff_core_base", () -> new Item(new Item.Properties()));
    }

    public GoetyTinker() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modBus);
        StaffMaterialStats.register(modBus);
        MaterialTraitShells.register(modBus);
        ModFluids.register(modBus);
    }
}
