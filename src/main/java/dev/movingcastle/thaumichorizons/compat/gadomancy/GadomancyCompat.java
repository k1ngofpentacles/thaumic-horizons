package dev.movingcastle.thaumichorizons.compat.gadomancy;

import dev.movingcastle.castlelib.shared.claw.ClawTargets;

/**
 * The only place that touches Gadomancy's API. Called from common setup only when Gadomancy is loaded, so no class of this
 * package (nor of Gadomancy) is resolved without it.
 */
public final class GadomancyCompat {
    private GadomancyCompat() {
    }

    public static void init() {
        ClawTargets.register(new VatClawTarget());
    }
}
