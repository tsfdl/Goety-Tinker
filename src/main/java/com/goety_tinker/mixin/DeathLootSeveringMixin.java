package com.goety_tinker.mixin;

import com.Polarice3.Goety.common.entities.hostile.illagers.HostileRedstoneGolem;
import com.goety_tinker.tinkering.SeveringDeathDrops;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.loot.LootTableIdCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;
import java.util.function.Consumer;

@Mixin(LivingEntity.class)
public abstract class DeathLootSeveringMixin implements SeveringDeathDrops.Capture {
    @Unique private DamageSource goety_tinker$lootSource;
    @Unique private ResourceLocation goety_tinker$lootId;
    @Unique private SeveringDeathDrops.Pending goety_tinker$pending;

    // Reset before loot generation; a canceled drops event never reaches the commit point below.
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), require = 1, allow = 1)
    private void goety_tinker$beginLoot(DamageSource source, CallbackInfo ci) {
        goety_tinker$pending = null;
        if ((Object)this instanceof HostileRedstoneGolem golem) SeveringDeathDrops.clear(golem);
    }

    // Forge's drops event does not identify which nested loot table produced a recipe.
    @WrapOperation(method = "dropFromLootTable", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;JLjava/util/function/Consumer;)V"), require = 1, allow = 1)
    private void goety_tinker$scopeLoot(LootTable table, LootParams params, long seed, Consumer<ItemStack> consumer,
            Operation<Void> original, DamageSource source, boolean recentlyHit) {
        DamageSource previousSource = goety_tinker$lootSource;
        ResourceLocation previousId = goety_tinker$lootId;
        try {
            goety_tinker$lootSource = source;
            ResourceLocation id = table.getLootTableId();
            goety_tinker$lootId = id == null ? LootTableIdCondition.UNKNOWN_LOOT_TABLE : id;
            original.call(table, params, seed, consumer);
        } finally {
            goety_tinker$lootSource = previousSource;
            goety_tinker$lootId = previousId;
        }
    }

    // Commit only after every LivingDropsEvent listener has run, before Forge spawns the collection.
    @Inject(method = "dropAllDeathLoot", at = @At(value = "INVOKE", remap = false,
            target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V"), require = 1, allow = 1)
    private void goety_tinker$commitLoot(DamageSource source, CallbackInfo ci, @Local Collection<ItemEntity> drops) {
        var pending = goety_tinker$pending;
        goety_tinker$pending = null;
        if (pending != null) SeveringDeathDrops.finish((LivingEntity)(Object)this, drops, pending);
    }

    @Inject(method = "dropAllDeathLoot", at = @At("RETURN"), require = 1)
    private void goety_tinker$discardLoot(DamageSource source, CallbackInfo ci) {
        goety_tinker$pending = null;
    }

    @Override
    public boolean goety_tinker$isMainDeathLoot(LootContext context) {
        return goety_tinker$lootSource != null && goety_tinker$lootSource == context.getParamOrNull(LootContextParams.DAMAGE_SOURCE)
                && goety_tinker$lootId != null && goety_tinker$lootId.equals(context.getQueriedLootTableId())
                && ((LivingEntity)(Object)this).captureDrops() != null;
    }

    @Override
    public void goety_tinker$rememberSevering(SeveringDeathDrops.Pending pending) {
        if (goety_tinker$pending == null) goety_tinker$pending = pending;
    }

    @Override
    public void goety_tinker$nativeTallSkull() {
        if (goety_tinker$pending != null && !goety_tinker$pending.golem()) goety_tinker$pending = null;
    }
}
