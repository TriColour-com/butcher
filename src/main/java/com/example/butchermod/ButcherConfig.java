package com.example.butchermod;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ButcherConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue HEALTH, CLEAVER_DAMAGE, HARPOON_RANGE, SLASH_DAMAGE;
    public static final ForgeConfigSpec.IntValue HARPOON_COOLDOWN, SLASH_COOLDOWN;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        HEALTH = b.comment("Max health (20 = 10 hearts). Applies to newly spawned Butchers.")
                .defineInRange("health", 100.0, 1.0, 1024.0);
        CLEAVER_DAMAGE = b.comment("Cleaver strike damage before armor. Applies to new Butchers.")
                .defineInRange("cleaverDamage", 8.0, 0.0, 100.0);
        HARPOON_COOLDOWN = b.comment("Seconds between harpoon throws.")
                .defineInRange("harpoonCooldownSeconds", 60, 1, 3600);
        HARPOON_RANGE = b.comment("Harpoon range in blocks.")
                .defineInRange("harpoonRange", 24.0, 6.0, 48.0);
        SLASH_DAMAGE = b.comment("Total damage of one slashing attack (8 = 4 hearts). Ignores armor.")
                .defineInRange("slashDamage", 8.0, 0.0, 100.0);
        SLASH_COOLDOWN = b.comment("Seconds between slashing attacks.")
                .defineInRange("slashCooldownSeconds", 20, 1, 3600);
        SPEC = b.build();
    }
}
