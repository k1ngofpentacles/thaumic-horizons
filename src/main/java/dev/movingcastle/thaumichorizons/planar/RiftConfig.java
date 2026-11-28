package dev.movingcastle.thaumichorizons.planar;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server config of the hungry rift (launch audit D3): whether it respects claims and unbreakable blocks. */
public final class RiftConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue UNRESTRICTED;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        UNRESTRICTED = b.comment("When true the hungry rift eats as in the original: no block-break event (claim and protection mods cannot stop it)",
                "and the opening bite takes unbreakable blocks such as bedrock. For anarchy servers.")
                .define("unrestrictedRiftEating", false);
        SPEC = b.build();
    }

    private RiftConfig() {
    }

    public static boolean unrestrictedEating() {
        try {
            return UNRESTRICTED.get();
        } catch (IllegalStateException notLoaded) {
            return false;
        }
    }

    /** For tests: set the switch (the value is restored by the caller). */
    public static void setUnrestrictedEating(boolean value) {
        UNRESTRICTED.set(value);
    }
}
