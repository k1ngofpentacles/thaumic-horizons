package dev.movingcastle.thaumichorizons.planar.plane;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config of the pocket planes: the master switch (the original's {@code enablePocketPlane}) and the radius scale. The original's radius was
 * {@code max(32, 0.75 * total vis)} on Thaumcraft 4 node totals; Thaumaturge nodes are about 2.5 times larger in amounts but a rift reads its node's
 * original list, so the scale is measured on host nodes (see docs/agents/retro/h7-2-notes.md): the default 0.65 puts an ordinary host node (total
 * 50 to 100) at radius 32 to 65, the original's usual sizes, and a tainted or large one at the cap of 127.
 */
public final class PlaneConfig {
    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED;
    private static final ModConfigSpec.DoubleValue RADIUS_SCALE;
    public static final double DEFAULT_SCALE = 0.65;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Whether a primordial pearl in a stable rift makes a pocket plane (the original's enablePocketPlane).")
                .define("enablePocketPlane", true);
        RADIUS_SCALE = b.comment("Plane radius = max(32, scale x the rift's total vis), capped at 127.").defineInRange("radiusScale", DEFAULT_SCALE, 0.05, 4.0);
        SPEC = b.build();
    }

    private PlaneConfig() {
    }

    public static boolean enabled() {
        try {
            return ENABLED.get();
        } catch (IllegalStateException notLoaded) {
            return true;
        }
    }

    public static double radiusScale() {
        try {
            return RADIUS_SCALE.get();
        } catch (IllegalStateException notLoaded) {
            return DEFAULT_SCALE;
        }
    }
}
