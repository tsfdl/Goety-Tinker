package com.goety_tinker;

import com.google.gson.JsonElement;
import com.google.gson.JsonSyntaxException;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;
import slimeknights.mantle.data.loadable.primitive.FloatLoadable;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.util.typed.TypedMap;
import slimeknights.tconstruct.library.materials.MaterialRegistry;
import slimeknights.tconstruct.library.materials.stats.IMaterialStats;
import slimeknights.tconstruct.library.materials.stats.MaterialStatType;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;

final class StaffMaterialStats {
    private interface InactiveStats extends IMaterialStats {
        @Override
        default List<Component> getLocalizedInfo() {
            return List.of();
        }

        @Override
        default List<Component> getLocalizedDescriptions() {
            return List.of();
        }

        @Override
        default void apply(ModifierStatsBuilder builder, float scale) {
            // 本轮只读取材料数值，不将其应用到魔杖。
        }
    }

    record Core(int durability, Integer wandLevel) implements InactiveStats {
        private static final int DEFAULT_DURABILITY = 50;
        // Mantle 的通用整数读取会截断小数；此字段只接受非负整数，缺省仍与 0 区分。
        private static final IntLoadable WAND_LEVEL = new IntLoadable(0, Integer.MAX_VALUE, IntLoadable.IntNetwork.VAR_INT) {
            @Override
            public Integer convert(JsonElement value, String key, TypedMap context) {
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isNumber()) {
                    throw new JsonSyntaxException(key + " must be a non-negative integer");
                }
                try {
                    return validate(value.getAsBigDecimal().intValueExact(), key);
                } catch (ArithmeticException | NumberFormatException exception) {
                    throw new JsonSyntaxException(key + " must be a non-negative integer", exception);
                }
            }
        };
        static final MaterialStatType<Core> TYPE = new MaterialStatType<>(
                new MaterialStatsId(GoetyTinker.MOD_ID, "staff_core"), new Core(DEFAULT_DURABILITY, null),
                RecordLoadable.create(
                        IntLoadable.FROM_ONE.defaultField("durability", DEFAULT_DURABILITY, false, Core::durability),
                        WAND_LEVEL.nullableField("wand_level", Core::wandLevel), Core::new));

        @Override
        public MaterialStatType<Core> getType() {
            return TYPE;
        }
    }

    record Shaft(float meleeDamage, int durability) implements InactiveStats {
        private static final int DEFAULT_DURABILITY = 40;
        static final MaterialStatType<Shaft> TYPE = new MaterialStatType<>(
                new MaterialStatsId(GoetyTinker.MOD_ID, "staff_shaft"), new Shaft(0, DEFAULT_DURABILITY),
                RecordLoadable.create(
                        FloatLoadable.ANY.defaultField("melee_damage", 0f, true, Shaft::meleeDamage),
                        IntLoadable.FROM_ONE.defaultField("durability", DEFAULT_DURABILITY, false, Shaft::durability), Shaft::new));

        @Override
        public MaterialStatType<Shaft> getType() {
            return TYPE;
        }
    }

    record Grip(float meleeSpeed, int durability) implements InactiveStats {
        private static final int DEFAULT_DURABILITY = 10;
        static final MaterialStatType<Grip> TYPE = new MaterialStatType<>(
                new MaterialStatsId(GoetyTinker.MOD_ID, "staff_grip"), new Grip(0, DEFAULT_DURABILITY),
                RecordLoadable.create(
                        FloatLoadable.ANY.defaultField("melee_speed", 0f, true, Grip::meleeSpeed),
                        IntLoadable.FROM_ONE.defaultField("durability", DEFAULT_DURABILITY, false, Grip::durability), Grip::new));

        @Override
        public MaterialStatType<Grip> getType() {
            return TYPE;
        }
    }

    static void register(IEventBus modBus) {
        modBus.addListener(StaffMaterialStats::onRegister);
    }

    private static void onRegister(RegisterEvent event) {
        if (!ForgeRegistries.Keys.ITEMS.equals(event.getRegistryKey())) {
            return;
        }
        var materials = MaterialRegistry.getInstance();
        materials.registerStatType(Core.TYPE);
        materials.registerStatType(Shaft.TYPE);
        materials.registerStatType(Grip.TYPE);
    }

    private StaffMaterialStats() {}
}
