package com.goety_tinker.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import slimeknights.tconstruct.tools.TinkerTools;

public final class ServantMeleeWeapons {
    private ServantMeleeWeapons() {}

    // The Sword Focus tag is narrower: servants also accept daggers and swashers.
    public static boolean isTinkerSword(ItemStack stack) {
        if (!stack.is(ItemTags.SWORDS)) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id != null && "tconstruct".equals(id.getNamespace());
    }

    public static boolean isTinkerAxe(ItemStack stack) {
        return stack.is(TinkerTools.handAxe.get()) || stack.is(TinkerTools.broadAxe.get());
    }
}
