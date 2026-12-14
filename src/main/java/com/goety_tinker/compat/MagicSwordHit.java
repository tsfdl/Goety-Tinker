package com.goety_tinker.compat;

import com.Polarice3.Goety.common.entities.projectiles.SwordProjectile;
import java.util.Set;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import slimeknights.tconstruct.library.modifiers.ModifierEntry;
import slimeknights.tconstruct.library.modifiers.ModifierHooks;
import slimeknights.tconstruct.library.modifiers.ModifierId;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.nbt.ToolStack;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.ModifierIds;

/** One server-side collision. Never dispatch the complete melee chain or use the owner's current weapon. */
public final class MagicSwordHit {
    private static final Set<ModifierId> SLAYERS = Set.of(ModifierIds.smite, ModifierIds.baneOfSssss,
        ModifierIds.antiaquatic, ModifierIds.cooling, ModifierIds.killager);

    private final ToolStack tool;
    private final ToolAttackContext context;
    private final float healthBefore;

    private MagicSwordHit(ToolStack tool, ToolAttackContext context, float healthBefore) {
        this.tool = tool;
        this.context = context;
        this.healthBefore = healthBefore;
    }

    public static MagicSwordHit create(SwordProjectile sword, EntityHitResult hit, float baseDamage, float knockback) {
        if (sword.level().isClientSide || !(hit.getEntity() instanceof LivingEntity target)
            || !(sword.getOwner() instanceof LivingEntity owner)) return null;
        ItemStack stack = sword.getItem();
        if (!stack.is(TinkerTools.sword.get()) && !stack.is(TinkerTools.cleaver.get())) return null;
        ToolStack tool = ToolStack.copyFrom(stack);
        if (tool.isBroken()) return null;
        // The existing spell chooses the base value. Do not apply held attributes or sharpness again.
        ToolAttackContext context = ToolAttackContext.attacker(owner).target(target).projectile(sword)
            .cooldown(1.0F).baseDamage(baseDamage).baseKnockback(knockback).build();
        return new MagicSwordHit(tool, context, target.getHealth());
    }

    public float knockbackLevels(float levels) {
        for (ModifierEntry entry : tool.getModifierList()) {
            if (ModifierIds.knockback.equals(entry.getId())) {
                // Goety multiplies levels by 0.5 later. Tinkers operates on the actual strength.
                float strength = levels * 0.5F;
                return 2.0F * entry.getHook(ModifierHooks.MELEE_HIT).beforeMeleeHit(
                    tool, entry, context, context.getBaseDamage(), strength, strength);
            }
        }
        return levels;
    }

    public float damageBonus(float original) {
        float base = context.getBaseDamage();
        float bonus = original;
        for (ModifierEntry entry : tool.getModifierList()) {
            if (SLAYERS.contains(entry.getId())) {
                float current = base + bonus;
                float modified = entry.getHook(ModifierHooks.MELEE_DAMAGE).getMeleeDamage(tool, entry, context, base, current);
                bonus += modified - current;
            }
        }
        return bonus;
    }

    public void afterHit() {
        float dealt = Math.max(0.0F, healthBefore - context.getLivingTarget().getHealth());
        for (ModifierEntry entry : tool.getModifierList()) {
            if (ModifierIds.fiery.equals(entry.getId()) || ModifierIds.baneOfSssss.equals(entry.getId())) {
                entry.getHook(ModifierHooks.MELEE_HIT).afterMeleeHit(tool, entry, context, dealt);
            }
        }
    }
}
