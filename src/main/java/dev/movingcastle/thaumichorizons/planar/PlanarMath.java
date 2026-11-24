package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The numbers of the planar rift as pure functions (original {@code TileVortex}, {@code TileVortexStabilizer},
 * {@code TileTransductionAmplifier}): growth, hunger, collapse timing, the attenuator ray, the amplifier boost.
 * Nothing here touches a level, so the tests drive every rule directly.
 */
public final class PlanarMath {
    /** The rift grows for this many ticks before it is a full vortex (core scale = count / GROWN). */
    public static final int GROWN = 50;
    /** A hungry rift collapses once its count passes this. */
    public static final int COLLAPSE_AT = 2400;
    /** Ticks the collapse animation runs before the block is removed. */
    public static final int COLLAPSE_TICKS = 25;
    /** Attenuator beams that hold a rift stable. */
    public static final int HOLD_BEAMS = 6;
    public static final int ATTENUATOR_RANGE = 10;
    /** Vis per aspect one active amplifier adds to its node's base. */
    public static final int AMPLIFIER_BOOST = 10;
    public static final double PULL_RANGE = 15.0;

    private PlanarMath() {
    }

    /** What the count gains each tick once the rift is grown: {@code 6 - beams}, never below 0. */
    public static int hungerStep(int beams) {
        return Math.max(0, HOLD_BEAMS - beams);
    }

    public static boolean collapses(int count) {
        return count > COLLAPSE_AT;
    }

    /** Ticks from a grown rift (count = {@link #GROWN}) with constant beams until the count passes {@link #COLLAPSE_AT}; -1 when it never does. */
    public static int ticksToCollapse(int beams) {
        int step = hungerStep(beams);
        if (step == 0) {
            return -1;
        }
        return (COLLAPSE_AT - GROWN) / step + 1;
    }

    /** Pull strength at a distance: {@code (1 - d / 15)^2}, 0 beyond the range. */
    public static double pullStrength(double distance) {
        if (distance >= PULL_RANGE) {
            return 0.0;
        }
        double f = 1.0 - distance / PULL_RANGE;
        return f * f;
    }

    /** The pull multiplier {@code 2 - beams / 3}: a hungry rift with fewer beams pulls harder. */
    public static double pullMultiplier(int beams) {
        return 2.0 - beams / 3.0;
    }

    /** Damage dealt next to a hungry rift, {@code 3 - beams / 2}. */
    public static float contactDamage(int beams) {
        return 3.0F - beams / 2.0F;
    }

    /** Chance (as 1 in N, N = this) per block-eating attempt: 1 in max(1, beams). */
    public static int eatOneIn(int beams) {
        return Math.max(1, beams);
    }

    // ---------------------------------------------------------------- the attenuator ray
    /** What one cell of the beam path holds. */
    public enum Cell {
        EMPTY, BLOCKER, TARGET
    }

    /**
     * The first thing the beam meets within {@code range} cells in front of the attenuator (cell 1 is the neighbour): the distance
     * of the first {@link Cell#TARGET}, or 0 when a {@link Cell#BLOCKER} or the end of the range comes first.
     */
    public static int firstTarget(int range, IntFunction<Cell> cellAt) {
        for (int i = 1; i <= range; i++) {
            Cell c = cellAt.apply(i);
            if (c == Cell.TARGET) {
                return i;
            }
            if (c == Cell.BLOCKER) {
                return 0;
            }
        }
        return 0;
    }

    // ---------------------------------------------------------------- the amplifier
    /** Every aspect of the list raised by {@code delta}. */
    public static AspectList raised(AspectList list, int delta) {
        AspectList out = AspectList.EMPTY;
        for (AspectInstance e : list.entries()) {
            out = out.add(e.aspect(), e.amount() + delta);
        }
        return out;
    }

    /** Every aspect lowered by {@code delta}; an aspect that reaches 0 is dropped. */
    public static AspectList lowered(AspectList list, int delta) {
        AspectList out = AspectList.EMPTY;
        for (AspectInstance e : list.entries()) {
            if (e.amount() - delta > 0) {
                out = out.add(e.aspect(), e.amount() - delta);
            }
        }
        return out;
    }

    /** The stock of a node after its base changed: never above the new base, aspects the base lost are dropped. */
    public static AspectList clampedTo(AspectList stock, AspectList base) {
        List<AspectInstance> out = new ArrayList<>();
        for (AspectInstance e : stock.entries()) {
            int cap = base.amountOf(e.aspect());
            if (cap > 0) {
                out.add(new AspectInstance(e.aspect(), Math.min(e.amount(), cap)));
            }
        }
        return AspectList.ofEntries(out);
    }

    /** What an amplifier does every 50 active ticks, by how many of the four side amplifiers of the node are active (the original's thresholds). */
    public static boolean makesRift(int activeSides) {
        return activeSides > 3;
    }

    public static boolean leaksFlux(int activeSides) {
        return activeSides > 2;
    }

    public static boolean zapsNearby(int activeSides) {
        return activeSides > 1;
    }
}
