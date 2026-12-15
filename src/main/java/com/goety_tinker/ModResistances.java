package com.goety_tinker;

import com.Polarice3.Goety.init.ModTags.DamageTypes;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

@Mod.EventBusSubscriber(modid = GoetyTinker.ID)
public final class ModResistances {
    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, GoetyTinker.ID);
    private record Resistance(TagKey<DamageType> tag, RegistryObject<Attribute> attribute) {}

    private static final List<Resistance> TYPES = List.of(
            define("elemental", DamageTypes.ELEMENTAL), define("fire", DamageTypes.FIRE_ATTACKS),
            define("magic_fire", DamageTypes.MAGIC_FIRE), define("hellfire", DamageTypes.HELLFIRE),
            define("frost", DamageTypes.FROST_ATTACKS), define("shock", DamageTypes.SHOCK_ATTACKS),
            define("water", DamageTypes.WATER_ATTACKS), define("soul", DamageTypes.SOUL));

    private ModResistances() {}

    private static Resistance define(String name, TagKey<DamageType> tag) {
        String id = name + "_resistance";
        return new Resistance(tag, ATTRIBUTES.register(id, () -> new RangedAttribute(
                "attribute.name." + GoetyTinker.ID + "." + id, 0, 0, Double.MAX_VALUE).setSyncable(true)));
    }

    static void register(IEventBus bus) {
        ATTRIBUTES.register(bus);
        bus.addListener(ModResistances::attach);
    }

    private static void attach(EntityAttributeModificationEvent event) {
        for (var type : event.getTypes()) {
            for (var resistance : TYPES) {
                Attribute attribute = resistance.attribute().get();
                if (!event.has(type, attribute)) event.add(type, attribute);
            }
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        var target = event.getEntity();
        float amount = event.getAmount();
        if (target.level().isClientSide || amount <= 0) return;

        // Resolve live tags independently so parent and child resistances both apply before armor.
        double total = 0;
        for (var resistance : TYPES) {
            if (event.getSource().is(resistance.tag())) {
                var instance = target.getAttribute(resistance.attribute().get());
                if (instance != null) total += instance.getValue();
            }
        }
        if (total > 0) event.setAmount((float) (amount * Math.max(0.0, 1.0 - total)));
    }
}
