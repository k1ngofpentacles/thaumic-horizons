package dev.movingcastle.thaumichorizons.golem;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;

/**
 * Whether the host has {@code GolemSpaceNavigation} (ship decks under Sable). An early Thaumaturge "1.1.1" build (upstream
 * 67a4552b7d) lacks it, and linking it there throws {@code NoClassDefFoundError} and stops the game from loading. The class is
 * probed once, by name and without linking it; every use goes through {@link SpaceNavigationLink}, which is only touched when the
 * probe found it. Without it, powder golems keep plain ground navigation, and one warning says so.
 */
public final class SpaceNavigationGuard {
    static final String CLASS_NAME = "com.leclowndu93150.thaumaturge.content.golem.ai.GolemSpaceNavigation";

    private static volatile Boolean present;
    /** Set only by the pack tests, to walk the fallback path with the class present. */
    private static volatile Boolean testOverride;

    private SpaceNavigationGuard() {
    }

    /** Whether ship-deck navigation can be used; the probe runs once, on first use. */
    public static boolean available() {
        Boolean override = testOverride;
        if (override != null) {
            return override;
        }
        Boolean known = present;
        if (known == null) {
            known = probe();
            present = known;
        }
        return known;
    }

    private static synchronized boolean probe() {
        if (present != null) {
            return present;
        }
        try {
            Class.forName(CLASS_NAME, false, SpaceNavigationGuard.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            ThaumicHorizons.LOG.warn("Thaumaturge has no {} (an early 1.1.1 build?): powder golems use plain ground navigation and cannot path over Sable ship decks. Update Thaumaturge to fix this.", CLASS_NAME);
            return false;
        }
    }

    /** Pack tests only: {@code false} forces the fallback path, {@code null} restores the probe. */
    public static void overrideForTests(Boolean value) {
        testOverride = value;
    }
}
