package dev.movingcastle.thaumichorizons.planar.plane;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.TreeMap;

/**
 * A plane's aspect profile: the rift's total vis {@code total} (the original's {@code visSize}) and the share of each term (the original's
 * {@code aspectFraction}). Derived once when the plane is created and saved with the record, so a later change to the weight table never
 * changes an existing plane's shares. The presence gate ({@link TermGates}) is read live at {@link #has}, so a gate or table change
 * reaches chunks of an existing plane not yet generated (accepted pre-launch, user PW-2).
 */
public record PlaneProfile(int total, Map<String, Double> fractions) {
    public static final PlaneProfile EMPTY = new PlaneProfile(1, Map.of());
    public static final Codec<PlaneProfile> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("total").forGetter(PlaneProfile::total),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("fractions").forGetter(PlaneProfile::fractions)).apply(i, PlaneProfile::new));

    /** Share of a term, 0 when absent. */
    public double f(String term) {
        return this.fractions.getOrDefault(term, 0.0);
    }

    /**
     * The original's {@code getAmount(term) > 0}, except for gated terms (a split's extra share, see {@link TermGates}), which count only
     * from their threshold (user, PW-2). The epsilon lets a share exactly at the threshold count.
     */
    public boolean has(String term) {
        double f = this.f(term);
        double gate = TermGates.threshold(term);
        return gate > 0.0 ? f + 1e-9 >= gate : f > 0.0;
    }

    /** The term's amount in the original's units ({@code getAmount}). */
    public double amount(String term) {
        return this.f(term) * this.total;
    }

    /** A profile from absolute term amounts (tests and tools); the total is the sum, at least 1. */
    public static PlaneProfile ofAmounts(Map<String, Double> amounts) {
        double sum = 0.0;
        for (double v : amounts.values()) {
            sum += v;
        }
        int total = (int) Math.max(1, Math.round(sum));
        Map<String, Double> f = new TreeMap<>();
        for (Map.Entry<String, Double> e : amounts.entrySet()) {
            if (e.getValue() > 0.0) {
                f.put(e.getKey(), e.getValue() / total);
            }
        }
        return new PlaneProfile(total, f);
    }
}
