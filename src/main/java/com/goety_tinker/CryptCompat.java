package com.goety_tinker;

import com.Polarice3.Goety.common.blocks.ModBlocks;
import com.Polarice3.Goety.common.entities.ModEntityType;
import com.tsfdl.cryptlibrary.ApostleSmiteEvent;
import com.tsfdl.cryptlibrary.FangsHeadRegistry;
import com.tsfdl.cryptlibrary.ObsidianMonolithEfficiencyEvent;
import com.tsfdl.cryptlibrary.OffhandStaffEligibility;
import com.tsfdl.cryptlibrary.PrisonerMiningEligibility;
import com.tsfdl.cryptlibrary.SoulMenderEligibility;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import slimeknights.tconstruct.common.TinkerTags;
import slimeknights.tconstruct.library.tools.capability.EntityModifierCapability;
import slimeknights.tconstruct.library.tools.context.EquipmentContext;
import slimeknights.tconstruct.library.tools.helper.ModifierUtil;
import slimeknights.tconstruct.tools.TinkerTools;
import slimeknights.tconstruct.tools.data.ModifierIds;
import slimeknights.tconstruct.tools.entity.ThrownTool;
import slimeknights.tconstruct.world.TinkerHeadType;
import slimeknights.tconstruct.world.TinkerWorld;

@Mod.EventBusSubscriber(modid = GoetyTinker.ID)
public final class CryptCompat {
    private CryptCompat() {}

    static void register() {
        OffhandStaffEligibility.register(id("staff"), (player, stack) -> stack.is(GoetyTinker.STAFF.get()));
        PrisonerMiningEligibility.register(id("pickaxes"), stack -> stack.is(TinkerTools.pickaxe.get())
                || stack.is(TinkerTools.pickadze.get()) || stack.is(TinkerTools.warPick.get())
                || stack.is(TinkerTools.sledgeHammer.get()) || stack.is(TinkerTools.veinHammer.get()));
        SoulMenderEligibility.register(stack -> stack.is(TinkerTags.Items.DURABILITY));

        head("blaze", EntityType.BLAZE, TinkerHeadType.BLAZE);
        head("enderman", EntityType.ENDERMAN, TinkerHeadType.ENDERMAN);
        head("stray", EntityType.STRAY, TinkerHeadType.STRAY);
        head("husk", EntityType.HUSK, TinkerHeadType.HUSK);
        head("drowned", EntityType.DROWNED, TinkerHeadType.DROWNED);
        head("spider", EntityType.SPIDER, TinkerHeadType.SPIDER);
        head("cave_spider", EntityType.CAVE_SPIDER, TinkerHeadType.CAVE_SPIDER);
        head("piglin_brute", EntityType.PIGLIN_BRUTE, TinkerHeadType.PIGLIN_BRUTE);
        head("zombified_piglin", EntityType.ZOMBIFIED_PIGLIN, TinkerHeadType.ZOMBIFIED_PIGLIN);
        head("hostile_redstone_golem", () -> ModEntityType.HOSTILE_REDSTONE_GOLEM.get(),
                () -> ModBlocks.REDSTONE_GOLEM_SKULL_ITEM.get());
        head("hostile_redstone_monstrosity", () -> ModEntityType.HOSTILE_REDSTONE_MONSTROSITY.get(),
                () -> ModBlocks.REDSTONE_MONSTROSITY_HEAD_ITEM.get());
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(GoetyTinker.ID, path);
    }

    private static void head(String name, EntityType<?> entity, TinkerHeadType type) {
        head(name, () -> entity, () -> TinkerWorld.headItems.get(type));
    }

    private static void head(String name, Supplier<EntityType<?>> entity, Supplier<Item> item) {
        FangsHeadRegistry.register(id(name), ctx -> ctx.killed().getType() == entity.get(),
                ctx -> new ItemStack(item.get()));
    }

    @SubscribeEvent
    public static void direct(ApostleSmiteEvent.Direct event) {
        int level = 0;
        for (var entry : new EquipmentContext(event.getAttacker()).iterateTools()) {
            var modifier = entry.modifier();
            // Legacy smite truncates each entry; the library takes max with vanilla.
            if (ModifierIds.smite.equals(modifier.getId())) level += modifier.getEffectiveLevel();
        }
        if (level > 0) event.addLevel(level);
    }

    @SubscribeEvent
    public static void projectile(ApostleSmiteEvent.Projectile event) {
        var shot = event.getProjectile();
        int level = shot instanceof ThrownTool thrown
                ? ModifierUtil.getModifierLevel(thrown.getDisplayTool(), ModifierIds.smite)
                : EntityModifierCapability.getOrEmpty(shot).getLevel(ModifierIds.holy);
        if (level > 0) event.addLevel(level);
    }

    @SubscribeEvent
    public static void monolith(ObsidianMonolithEfficiencyEvent event) {
        if (!(event.getSource().getDirectEntity() instanceof LivingEntity attacker) || attacker.level().isClientSide) return;
        float level = 0;
        for (var entry : new EquipmentContext(attacker).iterateTools()) {
            var modifier = entry.modifier();
            if (ModifierIds.haste.equals(modifier.getId())) level += modifier.getEffectiveLevel();
        }
        if (level > 0) event.addLevel(level);
    }
}
