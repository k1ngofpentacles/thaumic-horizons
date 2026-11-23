package dev.movingcastle.thaumichorizons.blood;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.core.Holder;

/**
 * The Seroconverter's table: which mob effects each aspect has an affinity for (original: the HashMaps in
 * {@code TileBloodInfuser}'s constructor). Generated into {@code data/thaumichorizons/tables/syringe_affinity.json}; it is read
 * once from the mod jar, so client (the screen's preview) and server (the output) always see the same table and the same
 * aspect order, which lets the menu sync a selection as small indices.
 */
public final class SyringeAffinity {
    private static final ResourceLocation TABLE = ThaumicHorizons.id("tables/syringe_affinity.json");
    private static final String RESOURCE = "/data/thaumichorizons/tables/syringe_affinity.json";
    private static Table table;

    private SyringeAffinity() {
    }

    /** Aspect ids in the table's fixed order (sorted), the index space of selections. */
    public static List<ResourceLocation> aspects() {
        return table().aspects;
    }

    /** Effect id -> weight of one aspect, or an empty map. */
    public static Map<ResourceLocation, Integer> weights(int aspectIndex) {
        Table t = table();
        return aspectIndex >= 0 && aspectIndex < t.aspects.size() ? t.weights.get(aspectIndex) : Map.of();
    }

    /** False for an aspect whose effects are all deferred to H3 (it has no row): hidden from the palette and refused by the menu. */
    public static boolean hasEffects(int aspectIndex) {
        return !weights(aspectIndex).isEmpty();
    }

    public static int maxEssentia() {
        return table().maxEssentia;
    }

    /** One computed effect: registry id, amplifier, duration in ticks (1 for instant effects). */
    public record Result(ResourceLocation effect, int amplifier, int duration) {
        public MobEffectInstance instance() {
            Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.getHolder(this.effect).orElse(null);
            return holder == null ? null : new MobEffectInstance(holder, this.duration, this.amplifier, false, true);
        }
    }

    /**
     * Original {@code getCurrentEffects}: sum amount x affinity per effect, then take {@code (total + 1) / 2} effects, each time the
     * one with the highest sum. Amplifier = weight / divisor, duration = per-weight x weight (instant effects: 1). Ties go to the
     * effect id sorted first (the original's HashMap order was arbitrary); a sum of 0 is never an effect.
     *
     * @param selected aspect indices, one entry per unit of essentia (repeats allowed)
     */
    public static List<Result> compute(List<Integer> selected) {
        Table t = table();
        Map<ResourceLocation, Integer> sums = new LinkedHashMap<>();
        int total = 0;
        for (int index : selected) {
            if (index < 0 || index >= t.aspects.size()) {
                continue;
            }
            total++;
            for (Map.Entry<ResourceLocation, Integer> e : t.weights.get(index).entrySet()) {
                sums.merge(e.getKey(), e.getValue(), Integer::sum);
            }
        }
        List<Result> out = new ArrayList<>();
        for (int i = 0; i < (total + 1) / 2; i++) {
            ResourceLocation best = null;
            int bestWeight = 0;
            for (Map.Entry<ResourceLocation, Integer> e : sums.entrySet()) {
                if (e.getValue() > bestWeight || (e.getValue() == bestWeight && best != null && e.getKey().compareTo(best) < 0 && bestWeight > 0)) {
                    best = e.getKey();
                    bestWeight = e.getValue();
                }
            }
            if (best == null) {
                break;
            }
            sums.remove(best);
            boolean instant = BuiltInRegistries.MOB_EFFECT.getHolder(best).map(h -> h.value().isInstantenous()).orElse(false);
            out.add(new Result(best, Math.min(255, bestWeight / t.amplifierDivisor), instant ? 1 : t.durationPerWeight * bestWeight));
        }
        return out;
    }

    /** Colour of a selection: the average of the aspects' colours weighted by essentia (the caller supplies the colours). */
    public static int mixColour(List<Integer> colours) {
        if (colours.isEmpty()) {
            return 0xFF0000;
        }
        long r = 0, g = 0, b = 0;
        for (int c : colours) {
            r += (c >> 16) & 255;
            g += (c >> 8) & 255;
            b += c & 255;
        }
        int n = colours.size();
        return (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }

    private static synchronized Table table() {
        if (table == null) {
            table = load();
        }
        return table;
    }

    private static Table load() {
        try (InputStream in = SyringeAffinity.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IOException("missing " + TABLE);
            }
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            Table t = new Table();
            t.amplifierDivisor = root.get("amplifier_divisor").getAsInt();
            t.durationPerWeight = root.get("duration_per_weight").getAsInt();
            t.maxEssentia = root.get("max_essentia").getAsInt();
            JsonObject aspects = root.getAsJsonObject("aspects");
            List<String> keys = new ArrayList<>(aspects.keySet());
            java.util.Collections.sort(keys);
            for (String key : keys) {
                t.aspects.add(ResourceLocation.parse(key));
                Map<ResourceLocation, Integer> row = new HashMap<>();
                for (Map.Entry<String, JsonElement> e : aspects.getAsJsonObject(key).entrySet()) {
                    row.put(ResourceLocation.parse(e.getKey()), e.getValue().getAsInt());
                }
                t.weights.add(row);
            }
            return t;
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("cannot read the syringe affinity table", e);
        }
    }

    private static final class Table {
        final List<ResourceLocation> aspects = new ArrayList<>();
        final List<Map<ResourceLocation, Integer>> weights = new ArrayList<>();
        int amplifierDivisor = 30;
        int durationPerWeight = 100;
        int maxEssentia = 8;
    }
}
