package com.goety_tinker.mixin;

import com.goety_tinker.tinkering.SeveringDeathDrops;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.recipe.modifiers.severing.SeveringRecipe;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.tools.modules.combat.SeveringModule;

import java.util.List;

@Mixin(value = SeveringModule.class, remap = false)
public abstract class SeveringModuleMixin {
    // A drops event is too late to defer the roll. Filter only this invocation, never the recipe cache.
    @ModifyExpressionValue(method = "processLoot", at = @At(value = "INVOKE",
            target = "Lslimeknights/tconstruct/library/recipe/modifiers/severing/SeveringRecipeCache;findRecipe(Lnet/minecraft/world/item/crafting/RecipeManager;Lnet/minecraft/world/entity/EntityType;)Ljava/util/List;"), require = 1, allow = 1)
    private List<SeveringRecipe> goety_tinker$defer(List<SeveringRecipe> recipes, IToolStackView tool,
            ModifierEntry modifier, List<ItemStack> loot, LootContext context) {
        return SeveringDeathDrops.defer(recipes, modifier, context);
    }
}
