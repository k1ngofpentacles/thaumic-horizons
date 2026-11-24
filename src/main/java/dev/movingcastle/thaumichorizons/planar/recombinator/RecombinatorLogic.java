package dev.movingcastle.thaumichorizons.planar.recombinator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.BinaryOperator;
import java.util.function.Predicate;
import net.minecraft.util.RandomSource;

/**
 * The Teleological Recombinator's rules as pure functions (original {@code TileRecombinator.processCombos} and {@code doMerge}):
 * the four candidate passes, the random look-around offset and the merge arithmetic. Generic over the aspect type so the tests run them on
 * plain strings; the block entity uses {@code Holder<IAspect>}.
 */
public final class RecombinatorLogic {
    /** Ticks of warm-up (active and powered) before the first merge, and the cap the count decays from. */
    public static final int WARMUP = 50;
    public static final int DEFAULT_INTERVAL = 20;

    private RecombinatorLogic() {
    }

    /**
     * The aspects the own node could fuse from its base list and the other node's base list. Four passes, the first non-empty one wins:
     * own primal x other primal, own primal x any other, any own x other primal, any x any. {@code combine} returns the compound of two
     * aspects or null; null results and results that are primal themselves are skipped. Each product appears once, in first-seen order.
     */
    public static <A> List<A> candidates(List<A> own, List<A> other, Predicate<A> primal, BinaryOperator<A> combine) {
        for (int pass = 1; pass <= 4; pass++) {
            LinkedHashSet<A> found = new LinkedHashSet<>();
            for (A a : own) {
                if ((pass <= 2) && !primal.test(a)) {
                    continue;
                }
                for (A b : other) {
                    if ((pass == 1 || pass == 3) && !primal.test(b)) {
                        continue;
                    }
                    A product = combine.apply(a, b);
                    if (product != null && !primal.test(product)) {
                        found.add(product);
                    }
                }
            }
            if (!found.isEmpty()) {
                return new ArrayList<>(found);
            }
        }
        return List.of();
    }

    /** The random look-around offset from the recombinator: triangular, {@code (a-b, c-d-1, e-f)} with each term {@code nextInt(5)}; x and z in -4..4, y in -5..3. */
    public static int[] offset(RandomSource random) {
        return new int[] {random.nextInt(5) - random.nextInt(5), random.nextInt(5) - random.nextInt(5) - 1, random.nextInt(5) - random.nextInt(5)};
    }

    /** One time in three the other node also loses a point of the component from its base (the original's {@code nextInt(3) == 0}). */
    public static boolean drainsOtherBase(RandomSource random) {
        return random.nextInt(3) == 0;
    }

    /** The own node itself (the offset straight down) is not a target. */
    public static boolean isSelf(int[] offset) {
        return offset[0] == 0 && offset[1] == -1 && offset[2] == 0;
    }

    /** The four lists after a merge. */
    public record Merged<K>(Map<K, Integer> ownBase, Map<K, Integer> ownCurrent, Map<K, Integer> otherBase, Map<K, Integer> otherCurrent) {
    }

    /**
     * Fuses {@code product} (made of {@code c0} and {@code c1}) into the own node: own base +1 product and current +1 product; one of the component the
     * own node holds comes off both (c0 preferred, as the original; c1 when c0 is not held, and also when taking c0 would leave the other node without
     * the second component to give); the other node loses 1 current of the other component and, when {@code drainOtherBase}, 1 base of it. Amounts
     * never go below zero and zero entries are dropped.
     */
    public static <K> Merged<K> merge(Map<K, Integer> ownBase, Map<K, Integer> ownCurrent, Map<K, Integer> otherBase, Map<K, Integer> otherCurrent, K product,
            K c0, K c1, boolean drainOtherBase) {
        boolean takeFirst = ownBase.getOrDefault(c0, 0) > 0;
        if (takeFirst && otherBase.getOrDefault(c1, 0) <= 0 && ownBase.getOrDefault(c1, 0) > 0 && otherBase.getOrDefault(c0, 0) > 0) {
            takeFirst = false;
        }
        K taken = takeFirst ? c0 : c1;
        K given = takeFirst ? c1 : c0;
        Map<K, Integer> ob = copy(ownBase);
        Map<K, Integer> oc = copy(ownCurrent);
        Map<K, Integer> tb = copy(otherBase);
        Map<K, Integer> tc = copy(otherCurrent);
        add(ob, product, 1);
        add(oc, product, 1);
        add(ob, taken, -1);
        add(oc, taken, -1);
        add(tc, given, -1);
        if (drainOtherBase) {
            add(tb, given, -1);
        }
        return new Merged<>(clean(ob), clean(oc), clean(tb), clean(tc));
    }

    private static <K> Map<K, Integer> copy(Map<K, Integer> m) {
        return new LinkedHashMap<>(m);
    }

    private static <K> void add(Map<K, Integer> m, K key, int delta) {
        m.merge(key, delta, Integer::sum);
        if (m.get(key) < 0) {
            m.put(key, 0);
        }
    }

    private static <K> Map<K, Integer> clean(Map<K, Integer> m) {
        m.values().removeIf(v -> v <= 0);
        return m;
    }
}
