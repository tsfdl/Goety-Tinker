package com.goety_tinker;

import com.Polarice3.Goety.common.events.spell.ChangeSoulEnergyEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = GoetyTinker.ID)
public final class ModEffects {
    static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, GoetyTinker.ID);
    static final RegistryObject<MobEffect> SOUL_GATHERING = beneficial("soul_gathering");
    static final RegistryObject<MobEffect> MYSTIC_POWER = beneficial("mystic_power");

    private ModEffects() {}

    private static RegistryObject<MobEffect> beneficial(String id) {
        return EFFECTS.register(id, () -> new MobEffect(MobEffectCategory.BENEFICIAL, 0) {});
    }

    @SubscribeEvent
    public static void onSoulGain(ChangeSoulEnergyEvent.Gain event) {
        int gain = event.getSoulChange();
        if (gain <= 0) return;
        MobEffectInstance effect = event.getEntity().getEffect(SOUL_GATHERING.get());
        if (effect != null) {
            event.setSoulChange((int) Math.round(gain * (1.0 + 0.5 * (effect.getAmplifier() + 1))));
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)
                || event.getAmount() <= 0 || !event.getSource().is(DamageTypeTags.WITCH_RESISTANT_TO)) return;
        MobEffectInstance effect = attacker.getEffect(MYSTIC_POWER.get());
        if (effect != null) {
            event.setAmount(event.getAmount() + effect.getAmplifier() + 1F);
        }
    }
}
