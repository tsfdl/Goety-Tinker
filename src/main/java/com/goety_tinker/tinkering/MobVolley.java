package com.goety_tinker.tinkering;

import com.Polarice3.Goety.common.entities.projectiles.DeathArrow;
import com.Polarice3.Goety.common.entities.projectiles.GhostArrow;
import com.goety_tinker.compat.GhostArrowMaterialAmmo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.tools.capability.EntityModifierCapability;
import slimeknights.tconstruct.library.tools.capability.PersistentDataCapability;
import slimeknights.tconstruct.library.tools.item.ModifiableArrowItem;
import slimeknights.tconstruct.library.tools.item.ranged.ModifiableLauncherItem;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;

/** The caller owns the central projectile. Only debited secondary arrows can be recovered. */
public final class MobVolley {
    private MobVolley() {}

    public static int launch(LivingEntity owner, ToolStack bow, ItemStack ammo, AbstractArrow primary,
                             Vec3 direction, float velocity, float accuracy) {
        return launch(owner, bow, ammo, primary, direction, velocity, accuracy, primary.getBaseDamage(), primary.getPierceLevel());
    }

    public static void applyHarpoonAmmo(LivingEntity owner, ItemStack ammo, AbstractArrow arrow, boolean primary) {
        if (!(arrow instanceof com.Polarice3.Goety.common.entities.projectiles.Harpoon)
                || !(ammo.getItem() instanceof ModifiableArrowItem)) return;
        ToolStack material = ToolStack.from(ammo);
        EntityModifierCapability.getCapability(arrow).addModifiers(material.getModifiers());
        var data = PersistentDataCapability.getOrWarn(arrow);
        for (var modifier : material.getModifiers()) {
            modifier.getHook(ModifierHooks.PROJECTILE_SHOT).onProjectileShoot(material, modifier, owner, ammo, arrow, arrow, data, primary);
        }
    }

    static int launch(LivingEntity owner, ToolStack bow, ItemStack ammo, AbstractArrow primary,
                      Vec3 direction, float velocity, float accuracy, double damage, byte pierce) {
        int paid = AmmoRecovery.beginVolley(owner, ammo, primary);
        int count = ammo.getCount();
        if (count == 1 || !(ammo.getItem() instanceof ArrowItem factory)) return 1;
        int fired = 1;
        for (int i = 0; i < count; i++) {
            if (i == count / 2) continue;
            ItemStack copy = ammo.copyWithCount(1);
            boolean recover = AmmoRecovery.eligible(i, count / 2, paid);
            if (!recover) copy.getOrCreateTag().putBoolean("tic_infinity", true);
            AbstractArrow extra;
            if (primary instanceof com.Polarice3.Goety.common.entities.projectiles.Harpoon) {
                extra = new com.Polarice3.Goety.common.entities.projectiles.Harpoon(owner.level(), owner);
                extra.setPierceLevel(pierce);
                extra.setShotFromCrossbow(primary.shotFromCrossbow());
                extra.setSoundEvent(net.minecraft.sounds.SoundEvents.CROSSBOW_HIT);
            } else if (primary instanceof GhostArrow) {
                extra = new GhostArrow(owner.level(),owner);
                if (factory instanceof ModifiableArrowItem && extra instanceof GhostArrowMaterialAmmo ghost) {
                    ghost.goety_tinker$bindMaterialAmmo(copy,owner);
                }
            } else if (primary instanceof DeathArrow) {
                extra = new DeathArrow(owner.level(),owner);
                if (factory instanceof ModifiableArrowItem) ((DeathArrowAmmo)extra).goety_tinker$bindAmmo(copy,owner);
                if (factory == net.minecraft.world.item.Items.SPECTRAL_ARROW) ((DeathArrowAmmo)extra).goety_tinker$markSpectral();
            } else extra = factory.createArrow(owner.level(),copy,owner);
            if (extra instanceof com.Polarice3.Goety.common.entities.projectiles.Harpoon harpoon
                    && copy.is(net.minecraft.world.item.Items.TIPPED_ARROW)) {
                // addEffect recalculates the color even for duplicate effects. Apply the complete payload once.
                var saved = new net.minecraft.nbt.CompoundTag();
                primary.addAdditionalSaveData(saved);
                ItemStack payload = copy.copy();
                if (saved.contains("CustomPotionEffects", 9)) {
                    payload.getOrCreateTag().put("CustomPotionEffects", saved.getList("CustomPotionEffects", 10));
                }
                harpoon.setEffectsFromItem(payload);
            } else {
                if (extra instanceof net.minecraft.world.entity.projectile.Arrow arrow) arrow.setEffectsFromItem(copy);
                MobLongbow.transferEffects(primary,extra);
            }
            if (primary.getPersistentData().contains(MobLongbow.MOB_ARROW_EFFECTS,9)) {
                extra.getPersistentData().put(MobLongbow.MOB_ARROW_EFFECTS,primary.getPersistentData().getList(MobLongbow.MOB_ARROW_EFFECTS,10).copy());
            }
            extra.setBaseDamage(damage);
            extra.setCritArrow(primary.isCritArrow());
            extra.setRemainingFireTicks(primary.getRemainingFireTicks());
            float angle = ModifiableLauncherItem.getAngleStart(count) + 10F * i;
            Vec3 vector = direction.yRot((float)Math.toRadians(angle));
            extra.shoot(vector.x,vector.y,vector.z,velocity,accuracy);
            applyHarpoonAmmo(owner, copy, extra, false);
            Runnable apply = () -> applyModifiers(owner,bow,copy,extra,false);
            if (primary instanceof GhostArrow && factory instanceof ModifiableArrowItem && extra instanceof GhostArrowMaterialAmmo ghost) {
                ghost.goety_tinker$launchMaterialAmmo(owner,apply);
            } else apply.run();
            extra.pickup = AbstractArrow.Pickup.DISALLOWED;
            if (recover && extra instanceof AmmoRecovery.Linked linked) linked.goety_tinker$allowRecovery(true);
            if (owner.level().addFreshEntity(extra)) fired++;
        }
        return fired;
    }

    public static void applyModifiers(LivingEntity owner, ToolStack bow, ItemStack ammo, AbstractArrow arrow, boolean primary) {
        var pickup = arrow.pickup;
        EntityModifierCapability.getCapability(arrow).addModifiers(bow.getModifiers());
        var data = PersistentDataCapability.getOrWarn(arrow);
        for (var modifier : bow.getModifiers()) {
            modifier.getHook(ModifierHooks.PROJECTILE_LAUNCH).onProjectileLaunch(bow,modifier,owner,ammo,arrow,arrow,data,primary);
        }
        arrow.pickup = pickup;
    }
}
