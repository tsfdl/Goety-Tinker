package com.goety_tinker;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.registries.RegisterEvent;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.tconstruct.library.modifiers.fluid.EffectLevel;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffect;
import slimeknights.tconstruct.library.modifiers.fluid.FluidEffectContext;

record HeartOfNightFluidEffect(int time) implements FluidEffect<FluidEffectContext.Entity> {
    private static final RecordLoadable<HeartOfNightFluidEffect> LOADER = RecordLoadable.create(
            IntLoadable.ANY_SHORT.requiredField("time", HeartOfNightFluidEffect::time), HeartOfNightFluidEffect::new);

    static void register(RegisterEvent event) {
        if (event.getRegistryKey() == Registries.RECIPE_SERIALIZER) {
            FluidEffect.ENTITY_EFFECTS.register(ResourceLocation.fromNamespaceAndPath(GoetyTinker.ID, "heart_of_the_night"), LOADER);
        }
    }

    static void grant(LivingEntity living, int ticks) {
        living.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, ticks));
        living.addEffect(new MobEffectInstance(ModEffects.SUNLIGHT_REFUSAL.get(), ticks));
    }

    @Override public RecordLoadable<HeartOfNightFluidEffect> getLoader() { return LOADER; }
    @Override public Component getDescription(RegistryAccess access) { return Component.empty(); }

    @Override
    public float apply(FluidStack fluid, EffectLevel scale, FluidEffectContext.Entity context, FluidAction action) {
        if (time <= 0) return 0;
        // Both effects share one fluid charge and a fixed duration, independent of tool scaling.
        if (action.execute() && !context.getLevel().isClientSide) {
            LivingEntity target = context.getLivingTarget();
            if (target != null) grant(target, time);
        }
        return 1;
    }
}
