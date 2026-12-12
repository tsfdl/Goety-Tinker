package com.goety_tinker;

import com.Polarice3.Goety.api.magic.SpellType;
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
import slimeknights.tconstruct.library.materials.stats.IRepairableMaterialStats;
import slimeknights.tconstruct.library.materials.stats.MaterialStatType;
import slimeknights.tconstruct.library.materials.stats.MaterialStatsId;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;
import slimeknights.tconstruct.library.tools.stat.ModifierStatsBuilder;
import slimeknights.tconstruct.library.tools.stat.ToolStats;

final class StaffMaterials {
    private static final ModifierDeferredRegister TRAITS = ModifierDeferredRegister.create(GoetyTinker.ID);

    static {
        for (String name : List.of(
                "abyss", "arcane_mystery", "black_veil", "burned_one", "conduit", "cursed",
                "cursed_repair", "dangerous_crystal", "dark_ward", "death_shot", "forest_resonance", "frost",
                "frost_haste", "frost_strike", "gale_bless", "gale_haste", "gale_momentum", "gale_shot",
                "gale_stride", "geomancy", "hardening", "hellfire_on_hit", "ill", "ill_hex", "ill_omen",
                "illager_disguise", "insight", "ley_resonance", "magic_conduit", "nature", "necromancy",
                "nether", "nether_bind", "nether_ward", "ocean_current", "opulence", "pillage", "purgatory",
                "shadow_haste", "soul_affinity", "soul_drain", "soul_gather", "soul_repair", "soul_strike",
                "storm", "sturdy_bone", "twist", "undead_fortify", "unholy", "void", "void_resonance",
                "weakness", "web_shot", "wild", "wind", "wind_ward", "wither")) {
            SpellType faction = switch (name) {
                case "abyss" -> SpellType.ABYSS;
                case "frost" -> SpellType.FROST;
                case "geomancy" -> SpellType.GEOMANCY;
                case "ill" -> SpellType.ILL;
                case "necromancy" -> SpellType.NECROMANCY;
                case "nether" -> SpellType.NETHER;
                case "storm" -> SpellType.STORM;
                case "void" -> SpellType.VOID;
                case "wild" -> SpellType.WILD;
                case "wind" -> SpellType.WIND;
                default -> SpellType.NONE;
            };
            TRAITS.register(name, () -> faction == SpellType.NONE ? new Modifier() : new Faction(faction));
        }
    }

    static final class Faction extends Modifier {
        private final SpellType type;

        Faction(SpellType type) {
            this.type = type;
        }

        SpellType type() {
            return type;
        }

        @Override
        public Component getDisplayName(int level) {
            return getDisplayName();
        }
    }

    private StaffMaterials() {}

    static void register(IEventBus bus) {
        TRAITS.register(bus);
        bus.addListener(StaffMaterials::registerStats);
    }

    private static void registerStats(RegisterEvent event) {
        if (event.getRegistryKey().equals(ForgeRegistries.Keys.ITEMS)) {
            var materials = MaterialRegistry.getInstance();
            materials.registerStatType(Core.TYPE);
            materials.registerStatType(Shaft.TYPE);
            materials.registerStatType(Grip.TYPE);
        }
    }

    private static MaterialStatsId id(String path) {
        return new MaterialStatsId(GoetyTinker.ID, path);
    }

    // Preserve an omitted level separately from an explicit zero, including during network sync.
    private static final IntLoadable WAND_LEVEL = new IntLoadable(0, Integer.MAX_VALUE, IntLoadable.IntNetwork.VAR_INT) {
        @Override
        public Integer convert(JsonElement value, String key, TypedMap context) {
            if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
                try {
                    int level = value.getAsBigDecimal().intValueExact();
                    if (level >= 0) {
                        return level;
                    }
                } catch (ArithmeticException | NumberFormatException ignored) {
                    // Report malformed and out-of-range values through the same data error.
                }
            }
            throw new JsonSyntaxException(key + " must be a non-negative integer");
        }
    };

    private interface PartStats extends IRepairableMaterialStats {
        // The native repair recipe divides this basis by three per standard material unit.
        static int repairBasis(int perMaterialUnit) { return 3 * perMaterialUnit; }

        @Override default List<Component> getLocalizedDescriptions() { return List.of(); }
    }

    record Core(Integer wandLevel) implements PartStats {
        static final MaterialStatType<Core> TYPE = new MaterialStatType<>(id("staff_core"), new Core(null),
                RecordLoadable.create(WAND_LEVEL.nullableField("wand_level", Core::wandLevel), Core::new));

        @Override public MaterialStatType<Core> getType() { return TYPE; }
        @Override public int durability() { return PartStats.repairBasis(50); }
        @Override public List<Component> getLocalizedInfo() { return List.of(); }
        @Override public void apply(ModifierStatsBuilder builder, float scale) {
            // Wand level is stored for the casting layer and is not an ordinary tool stat.
        }
    }

    record Shaft(float meleeDamage) implements PartStats {
        static final MaterialStatType<Shaft> TYPE = new MaterialStatType<>(id("staff_shaft"), new Shaft(0),
                RecordLoadable.create(FloatLoadable.ANY.defaultField("melee_damage", 0f, Shaft::meleeDamage), Shaft::new));

        @Override public MaterialStatType<Shaft> getType() { return TYPE; }
        @Override public int durability() { return PartStats.repairBasis(40); }
        @Override public List<Component> getLocalizedInfo() { return List.of(ToolStats.ATTACK_DAMAGE.formatValue(meleeDamage)); }
        @Override public void apply(ModifierStatsBuilder builder, float scale) {
            ToolStats.ATTACK_DAMAGE.add(builder, meleeDamage * scale);
        }
    }

    record Grip(float meleeSpeed) implements PartStats {
        static final MaterialStatType<Grip> TYPE = new MaterialStatType<>(id("staff_grip"), new Grip(0),
                RecordLoadable.create(FloatLoadable.ANY.defaultField("melee_speed", 0f, Grip::meleeSpeed), Grip::new));

        @Override public MaterialStatType<Grip> getType() { return TYPE; }
        @Override public int durability() { return PartStats.repairBasis(10); }
        @Override public List<Component> getLocalizedInfo() { return List.of(ToolStats.ATTACK_SPEED.formatValue(meleeSpeed)); }
        @Override public void apply(ModifierStatsBuilder builder, float scale) {
            ToolStats.ATTACK_SPEED.add(builder, meleeSpeed * scale);
        }
    }
}
