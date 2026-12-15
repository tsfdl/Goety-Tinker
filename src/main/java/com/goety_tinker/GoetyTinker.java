package com.goety_tinker;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import slimeknights.tconstruct.library.tools.part.PartCastItem;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;

@Mod(GoetyTinker.ID)
public final class GoetyTinker {
    public static final String ID = "goety_tinker";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    static final RegistryObject<StaffItem> STAFF = ITEMS.register("staff", StaffItem::new);
    static final RegistryObject<ToolPartItem> STAFF_CORE =
            ITEMS.register("staff_core", () -> new ToolPartItem(new Item.Properties(), StaffMaterials.Core.TYPE.getId()) {
                @Override
                public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
                    consumer.accept(StaffClientModels.coreExtension());
                }
            });
    static final RegistryObject<ToolPartItem> STAFF_SHAFT =
            ITEMS.register("staff_shaft", () -> new ToolPartItem(new Item.Properties(), StaffMaterials.Shaft.TYPE.getId()));
    static final RegistryObject<ToolPartItem> STAFF_GRIP =
            ITEMS.register("staff_grip", () -> new ToolPartItem(new Item.Properties(), StaffMaterials.Grip.TYPE.getId()));

    static {
        ITEMS.register("staff_core_base", () -> new Item(new Item.Properties()));
        registerStaffShaftCast("staff_shaft_cast");
        registerStaffShaftCast("staff_shaft_sand_cast");
        registerStaffShaftCast("staff_shaft_red_sand_cast");
    }

    private static void registerStaffShaftCast(String id) {
        ITEMS.register(id, () -> new PartCastItem(new Item.Properties(), STAFF_SHAFT));
    }

    public GoetyTinker() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        StaffMaterials.register(bus);
        StaffInteractionNetwork.register();
        ModEffects.EFFECTS.register(bus);
        ModResistances.register(bus);
        CryptCompat.register();
        SpellWard.register();
        ModFluids.register(bus);
        bus.addListener(HeartOfNightFluidEffect::register);
        StaffCoreRituals.register(bus);
        bus.addListener(HammerAttackModule::register);
        bus.addListener(ScytheAttackModule::register);
        bus.addListener(ScytheReachModifier::register);
    }
}
