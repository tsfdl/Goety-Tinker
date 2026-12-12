package com.goety_tinker;

import net.minecraftforge.eventbus.api.IEventBus;
import slimeknights.tconstruct.library.modifiers.Modifier;
import slimeknights.tconstruct.library.modifiers.util.ModifierDeferredRegister;

final class MaterialTraitShells {
    private static final ModifierDeferredRegister MODIFIERS = ModifierDeferredRegister.create(GoetyTinker.MOD_ID);
    // 仅保留材料 traits 数据引用的自有 ID；不注册玩法钩子。
    private static final String[] IDS = {
            "abyss", "arcane_mystery", "black_veil", "burned_one", "conduit", "cursed", "cursed_repair",
            "dangerous_crystal", "dark_ward", "death_shot", "forest_resonance", "frost", "frost_haste", "frost_strike",
            "gale_bless", "gale_haste", "gale_momentum", "gale_shot", "gale_stride", "geomancy", "hardening",
            "hellfire_on_hit", "ill", "ill_hex", "ill_omen", "illager_disguise", "insight", "ley_resonance",
            "magic_conduit", "nature", "necromancy", "nether", "nether_bind", "nether_ward", "ocean_current",
            "opulence", "pillage", "purgatory", "shadow_haste", "soul_affinity", "soul_drain", "soul_gather",
            "soul_repair", "soul_strike", "storm", "sturdy_bone", "twist", "undead_fortify", "unholy", "void",
            "void_resonance", "weakness", "web_shot", "wild", "wind", "wind_ward", "wither"
    };

    static void register(IEventBus modBus) {
        for (String id : IDS) {
            MODIFIERS.register(id, Modifier::new);
        }
        MODIFIERS.register(modBus);
    }

    private MaterialTraitShells() {}
}
