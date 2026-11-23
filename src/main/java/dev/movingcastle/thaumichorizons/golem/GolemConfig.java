package dev.movingcastle.thaumichorizons.golem;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config for the Animation Powder golem (H2). */
public final class GolemConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue SEAL_BINDING;
    /** Tests set this to force the option; null = use the config. */
    public static volatile Boolean testOverride;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        SEAL_BINDING = b.comment("Using any golem seal item on a temporary powder golem makes it permanent (a normal Thaumaturge golem that",
                "works placed seals, keeping its block skin and stats). Off: powder golems are always temporary.")
                .define("powderGolemSealBinding", true);
        SPEC = b.build();
    }

    private GolemConfig() {
    }

    public static boolean sealBinding() {
        Boolean forced = testOverride;
        if (forced != null) {
            return forced;
        }
        try {
            return SEAL_BINDING.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }
}
