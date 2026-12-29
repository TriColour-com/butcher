package com.example.butchermod;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ButcherConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue HEALTH, CLEAVER_DAMAGE, HARPOON_RANGE, SLASH_DAMAGE;
    public static final ForgeConfigSpec.IntValue HARPOON_COOLDOWN, SLASH_COOLDOWN,
            LOW_HARPOON_COOLDOWN, LOW_HEALTH_PERCENT, MEAL_HEAL,
            PUSH_SLOW_SECONDS;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        HEALTH = b.comment("Max health (40 = 20 hearts). Applies to newly spawned Butchers.")
                .defineInRange("health", 100.0, 1.0, 1024.0);
        CLEAVER_DAMAGE = b.comment("Cleaver strike damage before armor. Applies to new Butchers.")
                .defineInRange("cleaverDamage", 8.0, 0.0, 100.0);
        HARPOON_COOLDOWN = b.comment("Seconds between harpoon throws.")
                .defineInRange("harpoonSeconds", 15, 1, 3600);
        HARPOON_RANGE = b.comment("Harpoon range in blocks.")
                .defineInRange("harpoonRange", 24.0, 6.0, 48.0);
        SLASH_DAMAGE = b.comment("Total damage of one slashing attack (8 = 4 hearts). Ignores armor.")
                .defineInRange("slashDamage", 8.0, 0.0, 100.0);
        SLASH_COOLDOWN = b.comment("Seconds between slashing attacks.")
                .defineInRange("slashSeconds", 18, 1, 3600);
        LOW_HARPOON_COOLDOWN = b.comment("Seconds between harpoon throws while health is low.")
                .defineInRange("lowHealthHarpoonSeconds", 10, 1, 3600);
        LOW_HEALTH_PERCENT = b.comment("Health percentage that counts as low.")
                .defineInRange("lowHealthPercent", 30, 1, 99);
        MEAL_HEAL = b.comment("Health restored by eating a mob (20 = 10 hearts).")
                .defineInRange("mealHealth", 40, 0, 1024);
        PUSH_SLOW_SECONDS = b.comment("Seconds of Slowness II after his low-health shove.")
                .defineInRange("pushSlownessSeconds", 5, 0, 600);
        SPEC = b.build();
    }
}
