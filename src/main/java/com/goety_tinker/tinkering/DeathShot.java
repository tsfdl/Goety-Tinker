package com.goety_tinker.tinkering;

import com.Polarice3.Goety.common.entities.projectiles.DeathArrow;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.SpectralArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.tools.definition.module.material.ToolMaterialHook;
import slimeknights.tconstruct.library.tools.item.ModifiableArrowItem;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import slimeknights.tconstruct.library.tools.nbt.MaterialNBT;

public final class DeathShot {
   private static final MaterialStatsId BOWSTRING = new MaterialStatsId("tconstruct", "bowstring");
   private static final MaterialId UNHOLY_FABRIC = new MaterialId("goety_tinker", "unholy_fabric");

   private DeathShot() {
   }

   private static boolean hasDeathShot(IToolStackView tool) {
      if (tool.getModifierLevel(new ModifierId("goety_tinker", "death_shot")) <= 0) {
         return false;
      } else {
         List<MaterialStatsId> types = ToolMaterialHook.stats(tool.getDefinition());
         MaterialNBT materials = tool.getMaterials();
         int i = 0;

         for(int n = Math.min(types.size(), materials.size()); i < n; ++i) {
            if (BOWSTRING.equals(types.get(i)) && materials.get(i).matches(UNHOLY_FABRIC)) {
               return true;
            }
         }

         return false;
      }
   }

   public static AbstractArrow createArrow(ArrowItem factory, Level level, ItemStack ammo, LivingEntity shooter, IToolStackView tool) {
      return createArrow(factory, level, ammo, shooter, tool, () -> factory.createArrow(level, ammo, shooter));
   }

   public static AbstractArrow createArrow(ArrowItem factory, Level level, ItemStack ammo, LivingEntity shooter, IToolStackView tool, Supplier<AbstractArrow> originalFactory) {
      if (!hasDeathShot(tool)) {
         return (AbstractArrow)originalFactory.get();
      } else if (!ammo.isEmpty() && factory.getClass() == ModifiableArrowItem.class && ammo.getItem() == factory) {
         return materialArrow(level, ammo, shooter);
      } else {
         AbstractArrow original = (AbstractArrow)originalFactory.get();
         boolean spectral = original.getClass() == SpectralArrow.class;
         if (!spectral && original.getClass() != Arrow.class) {
            return original;
         } else {
            DeathArrow arrow = new DeathArrow(level, shooter);
            arrow.setEffectsFromItem(ammo);
            arrow.setBaseDamage(original.getBaseDamage());
            arrow.pickup = original.pickup;
            if (spectral) {
               ((DeathArrowAmmo)arrow).goety_tinker$markSpectral();
            }

            return arrow;
         }
      }
   }

   public static DeathArrow materialArrow(Level level, ItemStack ammo, LivingEntity shooter) {
      DeathArrow arrow = new DeathArrow(level, shooter);
      arrow.setEffectsFromItem(ammo);
      ((DeathArrowAmmo)arrow).goety_tinker$bindAmmo(ammo, shooter);
      return arrow;
   }
}
