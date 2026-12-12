package com.goety_tinker;

import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.library.tools.part.ToolPartItem;

@Mod(GoetyTinker.ID)
public final class GoetyTinker {
    public static final String ID = "goety_tinker";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    static {
        ITEMS.register("staff", StaffItem::new);
        ITEMS.register("staff_core", () -> new ToolPartItem(new Item.Properties(), StaffMaterials.Core.TYPE.getId()));
        ITEMS.register("staff_shaft", () -> new ToolPartItem(new Item.Properties(), StaffMaterials.Shaft.TYPE.getId()));
        ITEMS.register("staff_grip", () -> new ToolPartItem(new Item.Properties(), StaffMaterials.Grip.TYPE.getId()));
        ITEMS.register("staff_core_base", () -> new Item(new Item.Properties()));
    }

    public GoetyTinker() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        StaffMaterials.register(bus);
        ModFluids.register(bus);
    }
}
