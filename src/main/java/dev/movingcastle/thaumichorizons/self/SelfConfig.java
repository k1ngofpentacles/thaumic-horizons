package dev.movingcastle.thaumichorizons.self;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config for the self-infusions (H4): the Warped Tumor's capacity (original {@code warpedTumorValue}, default 50). */
public final class SelfConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue TUMOR;
    /** Tests set this to force the capacity; negative = use the config. */
    public static volatile int testTumor = -1;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        TUMOR = b.comment("How many points of warp the Warped Tumor self-infusion can hold.").defineInRange("warpedTumorValue", 50, 0, 500);
        SPEC = b.build();
    }

    private SelfConfig() {
    }

    public static int tumorCapacity() {
        if (testTumor >= 0) {
            return testTumor;
        }
        try {
            return TUMOR.get();
        } catch (IllegalStateException notLoaded) {
            return 50;
        }
    }
}
