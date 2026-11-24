package dev.movingcastle.thaumichorizons.planar.plane;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The plane's potion effects as pure rules (the original stored the list and never applied it). Every {@link #INTERVAL} ticks each player in a plane's
 * sphere gets each stored effect for {@link #DURATION} ticks, level I, ambient, without particles; so an effect lapses within 15 seconds of leaving.
 * The stored list keeps the original's order and its duplicate Speed (Motion, Travel); a plane with both gets Speed II, either alone Speed I (user, 2026-11-23).
 */
public final class PlaneEffectRules {
    public static final int INTERVAL = 100;
    public static final int DURATION = 300;
    /** Ticks after the last scan within which every effect is gone (15 seconds). */
    public static final int LAPSE_LIMIT = 15 * 20;

    private PlaneEffectRules() {
    }

    public record Effect(String id, int amplifier) {
    }

    /** The effects to apply for a stored list, duplicates folded into a higher level (at most II), first appearance order. */
    public static List<Effect> effects(List<String> stored) {
        Map<String, Integer> n = new LinkedHashMap<>();
        for (String id : stored) {
            n.merge(id, 1, Integer::sum);
        }
        List<Effect> out = new ArrayList<>();
        for (Map.Entry<String, Integer> e : n.entrySet()) {
            out.add(new Effect(e.getKey(), Math.min(1, e.getValue() - 1)));
        }
        return out;
    }

    /** Ticks an effect still has {@code sinceScan} ticks after the last scan that found the player inside (0 = gone). */
    public static int ticksLeft(int sinceScan) {
        return Math.max(0, DURATION - sinceScan);
    }

    /**
     * True when the effect is gone {@code sinceLeaving} ticks after the player left. The last scan that found the player inside ran at most
     * {@link #INTERVAL} ticks before, so the worst case is the full {@link #DURATION}, which is within {@link #LAPSE_LIMIT}.
     */
    public static boolean lapsed(int sinceLeaving) {
        return sinceLeaving >= DURATION;
    }

    /** True when a player at squared offset from the plane centre is inside its sphere. */
    public static boolean inside(double dx, double dy, double dz, int radius) {
        return dx * dx + dy * dy + dz * dz <= (double) radius * radius;
    }
}
