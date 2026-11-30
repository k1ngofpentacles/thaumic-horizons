package dev.movingcastle.thaumichorizons.client;

/**
 * Pure math for the Horizons research tab background (no client imports, so server-side tests can call it). The texture is a
 * unit square; the viewport shows one window of it, never past an edge, panned by the clamped map position.
 */
public final class ResearchBackdrop {
    private ResearchBackdrop() {
    }

    /** Window size as a fraction of the texture on one axis: {@code extent / max(512, w, h)} (TC4's 2x, enlarged only when needed). */
    public static float window(int extent, int w, int h) {
        return extent / (float) Math.max(512, Math.max(w, h));
    }

    /** Pan position 0..1 on one axis from the map position and the host's own clamp range (bounds are unscaled, zoom applied here). */
    public static float pan(int loc, int boundsMin, int boundsMax, float zoom) {
        int lo = (int) (boundsMin * zoom);
        int hi = (int) (boundsMax * zoom - 1.0F);
        if (hi <= lo) {
            return 0.5F;
        }
        float t = (loc - lo) / (float) (hi - lo);
        return t < 0 ? 0 : Math.min(t, 1);
    }

    /** Where the window starts in the unit texture: {@code t * (1 - window)}, so it ends at or before 1. */
    public static float start(float t, float window) {
        return t * (1.0F - window);
    }
}
