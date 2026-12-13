package com.goety_tinker;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegisterEvent;
import slimeknights.mantle.data.loadable.primitive.FloatLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.module.ModuleHook;
import slimeknights.tconstruct.library.tools.context.ToolAttackContext;
import slimeknights.tconstruct.library.tools.definition.module.ToolHooks;
import slimeknights.tconstruct.library.tools.definition.module.ToolModule;
import slimeknights.tconstruct.library.tools.definition.module.weapon.CircleWeaponAttack;
import slimeknights.tconstruct.library.tools.definition.module.weapon.MeleeHitToolHook;
import slimeknights.tconstruct.library.tools.helper.ToolAttackUtil;
import slimeknights.tconstruct.library.tools.nbt.IToolStackView;
import java.util.List;

public record ScytheAttackModule(float radius, float chargedRadius, float targetDistance)
        implements ToolModule, MeleeHitToolHook {
    private static final RecordLoadable<ScytheAttackModule> LOADER = RecordLoadable.create(
            FloatLoadable.ANY.requiredField("radius", ScytheAttackModule::radius),
            FloatLoadable.ANY.requiredField("charged_radius", ScytheAttackModule::chargedRadius),
            FloatLoadable.ANY.requiredField("target_distance", ScytheAttackModule::targetDistance),
            ScytheAttackModule::new);
    private static final CircleWeaponAttack NATIVE = new CircleWeaponAttack(2.0F);

    static void register(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.RECIPE_SERIALIZER) {
            ToolModule.LOADER.register(ResourceLocation.fromNamespaceAndPath(GoetyTinker.ID, "scythe_attack"), LOADER);
        }
    }

    @Override public RecordLoadable<ScytheAttackModule> getLoader() { return LOADER; }
    @Override public List<ModuleHook<?>> getDefaultHooks() { return List.of(ToolHooks.MELEE_HIT); }

    @Override
    public void afterMeleeHit(IToolStackView tool, ToolAttackContext context, float damage) {
        if (context.isExtraAttack()) return;
        Player player = context.getPlayerAttacker();
        if (player == null || context.isProjectile()) {
            NATIVE.afterMeleeHit(tool, context, damage);
            return;
        }
        Level level = player.level();
        if (level.isClientSide) return;
        ScytheCombat.absorb(tool, context, player);
        float range = context.getCooldown() > 0.9F ? chargedRadius : radius;
        if (range <= 0) return;
        Entity primary = context.getTarget();
        float bonus = ScytheCombat.sweepBonus(tool, damage);
        // 选敌范围跟随巫法大镰；每个副目标仍由匠魂独立结算。
        for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class,
                primary.getBoundingBox().inflate(range, 0.25D, range))) {
            if (tool.isBroken()) break;
            if (other == player || other == primary || player.isAlliedTo(other)
                    || !ToolAttackUtil.isAttackable(player, other)
                    || other instanceof ArmorStand stand && stand.isMarker()
                    || player.distanceToSqr(other) >= (double) targetDistance * targetDistance) continue;
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            other.knockback(0.4F, Mth.sin(yaw), -Mth.cos(yaw));
            ToolAttackContext hit = context.withAOETarget(other);
            if (ScytheCombat.performCircleHit(tool, hit, bonus, ToolAttackUtil::performAttack)) {
                ScytheCombat.absorb(tool, hit, player);
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                player.getSoundSource(), 1, 1);
        player.sweepAttack();
    }
}
