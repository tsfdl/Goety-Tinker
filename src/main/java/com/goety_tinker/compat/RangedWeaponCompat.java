package com.goety_tinker.compat;

import com.Polarice3.Goety.common.entities.ally.illager.PillagerServant;
import com.Polarice3.Goety.common.entities.ally.undead.skeleton.AbstractSkeletonServant;
import com.Polarice3.Goety.common.entities.hostile.servants.SkeletonVillagerServant;
import com.Polarice3.Goety.common.entities.neutral.AbstractHauntedArmor;
import com.goety_tinker.tinkering.MobLongbow;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="goety_tinker")
public final class RangedWeaponCompat {
    private RangedWeaponCompat() {}

    // Only these goal owners require explicit switching. Public goal eligibility is independent.
    @SubscribeEvent
    public static void changed(LivingEquipmentChangeEvent event) {
        LivingEntity mob = event.getEntity();
        if (mob.level().isClientSide || event.getSlot().isArmor()) return;
        ItemStack before = event.getFrom(), after = event.getTo();
        if (MobLongbow.isUsable(before) == MobLongbow.isUsable(after)
                && ServantCrossbow.isUsable(mob,before) == ServantCrossbow.isUsable(mob,after)) return;
        if (mob instanceof AbstractSkeleton skeleton) skeleton.reassessWeaponGoal();
        else if (mob instanceof AbstractSkeletonServant skeleton) skeleton.reassessWeaponGoal();
        else if (mob instanceof PillagerServant pillager) pillager.reassessWeaponGoal();
        else if (mob instanceof SkeletonVillagerServant villager) villager.reassessWeaponGoal();
        else if (mob instanceof AbstractHauntedArmor armor) armor.reassessWeaponGoal();
    }
}
