package dev.movingcastle.thaumichorizons.planar.plane;

import dev.movingcastle.thaumichorizons.planar.cloud.CloudKind;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudRules;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * The plane's finished generation passes (H7-3a) as pure functions of the plan: ravines, surface features (also on the lake floor of a water-topped
 * plane), underground features and Primordial Fossils, in the original's call order with a hook for the cloud pass (H7-3b) between ravines and surface
 * features. Formulas and numbers are {@code docs/design/h7-stub-generation.md} sections 1, 3, 4, 5 and 7 (reference: {@code h7-previews/gen_previews.py}).
 *
 * <p>Nothing here touches a chunk or the registries. {@link #build} derives every feature once per plan (every random draw comes from a hash or a
 * {@link Random} seeded by the plane seed and the feature's own position, so no state crosses chunks) and indexes the blocks by chunk; the painter
 * only looks its chunk up. Cells are {@code (x, y, z, key)} in absolute coordinates; a key names a block ({@link FeatureStates}).
 * Nothing lands within 6 blocks (Chebyshev) of the arrival pad's centre or at or outside the shell.
 */
public final class PlaneFeatures {
    /** One block of a feature: absolute position and the block key ({@code "eye"}, {@code "spike_metal@up"}, {@code "air"}, ...). */
    public record Cell(int x, int y, int z, String key) {
    }

    /** The arrival pad keep-out: cells with both |x| and |z - cz| at most this are dropped (the pad is 5 x 5, the spec keeps 4 more blocks clear). */
    public static final int PAD_CLEAR = 6;
    public static final int MAX_GEODES = 16;
    public static final int MAX_FOSSILS = 2;

    private static final int S_RAVINE = 0x5A40;
    private static final int S_SURFACE = 0x5A50;
    private static final int S_ROLL = 300; // column roll salts 300..306
    private static final int S_RAVINE_SPIKE = 0x5A60;
    private static final int S_FOSSIL = 0x5A70;
    private static final int S_GEODE = 0x5A80;
    private static final int S_BED = 0x5A90;
    private static final int S_CAVE = 0x5AA0;
    private static final int S_CLOUD = 0x5AB0;

    private static final String[] TERM_NAMES = {"earth", "water", "air", "fire", "order", "entropy", "weather", "plant", "light", "crystal", "life", "flesh", "death",
            "hunger", "senses", "weapon", "beast", "eldritch", "metal", "energy", "trap", "mine"};
    private static final int[] TERM_COLOURS = {0x56C000, 0x3CD4FC, 0xFFFF7E, 0xFF5A01, 0xD5D4EC, 0x404040, 0xFFFFFF, 0x01AC00, 0xFFF663, 0x80FFFF, 0xDE0005, 0xEE478D,
            0x887788, 0x9A0305, 0x0FD9FF, 0xC05050, 0x9F6409, 0x805080, 0xB5B5CD, 0xC0FFFF, 0x9A8080, 0xDCD2D8};
    private static final String[] DYE_NAMES = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple", "blue",
            "brown", "green", "red", "black"};
    private static final int[][] DYE_RGB = {{240, 240, 240}, {235, 130, 40}, {200, 80, 190}, {90, 180, 230}, {250, 215, 60}, {130, 205, 40}, {240, 140, 170},
            {70, 80, 85}, {160, 160, 155}, {25, 155, 160}, {135, 50, 185}, {55, 65, 170}, {130, 85, 50}, {95, 125, 30}, {175, 45, 40}, {30, 30, 35}};

    private final PlanePlan plan;
    private final PlaneProfile p;
    private final int radius;
    private final int cz;
    private volatile Built built;

    /** The finished index: blocks by chunk in pass order, the ravine depth map and the feature counts. */
    public static final class Built {
        final Map<Long, int[]> ravine = new HashMap<>();
        final Map<Long, List<Cell>> byChunk = new HashMap<>();
        final Map<String, Integer> counts = new LinkedHashMap<>();
        /** Cloud blocks by chunk (painted by {@link #paintClouds}) and the planned bodies (tests). */
        final Map<Long, List<Cell>> cloudsByChunk = new HashMap<>();
        final List<CloudBody> bodies = new ArrayList<>();
        int cells;
    }

    /** One planned cloud body: its kind, centre of the lower layer and block count. */
    public record CloudBody(CloudKind kind, int x, int y, int z, int blocks) {
    }

    public PlaneFeatures(PlanePlan plan) {
        this.plan = plan;
        this.p = plan.profile;
        this.radius = plan.radius;
        this.cz = plan.cz;
    }

    // ================================================================ drivers (pure, shared with tests)
    public static double ravineScore(PlaneProfile p) {
        double r = p.f(Terms.ENTROPY) + p.f(Terms.MINE) + 0.5 * p.f(Terms.VOID) + 0.5 * p.f(Terms.TRAP) + 0.5 * p.f(Terms.MOTION) - p.f(Terms.ORDER)
                - 0.5 * p.f(Terms.CRAFT);
        return Math.max(0.0, Math.min(1.0, r));
    }

    public static int ravineCount(PlaneProfile p, int radius) {
        double r = ravineScore(p);
        return r >= 0.05 ? (int) Math.round(r * radius / 8.0) : 0;
    }

    /** Bone driver {@code Death + Undead + 0.5 Hunger}. */
    public static double boneDriver(PlaneProfile p) {
        return p.f(Terms.DEATH) + p.f(Terms.UNDEAD) + 0.5 * p.f(Terms.HUNGER);
    }

    /** Spike driver {@code Weapon + 0.5 Trap (+ 0.5 Hunger with Beast)}. */
    public static double spikeDriver(PlaneProfile p) {
        return p.f(Terms.WEAPON) + 0.5 * p.f(Terms.TRAP) + (p.f(Terms.BEAST) > 0 ? 0.5 * p.f(Terms.HUNGER) : 0.0);
    }

    public static double eyeDriver(PlaneProfile p) {
        return p.f(Terms.SENSES) > 0 ? p.f(Terms.SENSES) + 0.5 * p.f(Terms.ELDRITCH) : 0.0;
    }

    public static double fleshDriver(PlaneProfile p) {
        return p.f(Terms.FLESH) + 0.5 * p.f(Terms.HUNGER);
    }

    public static double dustDriver(PlaneProfile p, int life) {
        return Math.max(0.0, p.f(Terms.ENTROPY) + p.f(Terms.VOID) + 0.5 * p.f(Terms.DEATH) - p.f(Terms.WATER) - 0.5 * life / 100.0);
    }

    public static int geodeCount(PlaneProfile p, int radius) {
        double n = Math.round(p.f(Terms.CRYSTAL) * Math.pow(radius, 3) / 20000.0);
        return (int) Math.max(0, Math.min(MAX_GEODES, n));
    }

    public static double deepDriver(PlaneProfile p) {
        double c = p.f(Terms.CRYSTAL);
        return (c > 0 || p.f(Terms.LIGHT) + p.f(Terms.EXCHANGE) >= 0.2) ? c + 0.5 * p.f(Terms.LIGHT) + 0.5 * p.f(Terms.EXCHANGE) : 0.0;
    }

    /** The fossil chance {@code clamp(0.25 + 0.5 (R - 32) / 95 + Eldritch + 0.5 Void + 0.5 Death, 0, 1)} (user: by chance, 25% to 75% before the aspects). */
    public static double fossilChance(PlaneProfile p, int radius) {
        double v = 0.25 + 0.5 * (radius - 32) / 95.0 + p.f(Terms.ELDRITCH) + 0.5 * p.f(Terms.VOID) + 0.5 * p.f(Terms.DEATH);
        return Math.max(0.0, Math.min(1.0, v));
    }

    /** Number of fossil fragments of a plane: none by the chance, else one, a second half the time from radius 96 (cap {@link #MAX_FOSSILS}). */
    public static int fossilFragments(PlaneProfile p, int radius, long seed) {
        Random rnd = new Random(seed ^ 0xF055115L);
        if (!(rnd.nextDouble() < fossilChance(p, radius))) {
            return 0;
        }
        return radius >= 96 && rnd.nextDouble() < 0.5 ? 2 : 1;
    }

    // ---------------------------------------------------------------- clouds (H7-3b)
    /** The cloud kinds that take part in a plane, with their weights (stub-generation doc section 2). */
    public static Map<CloudKind, Double> cloudWeights(PlaneProfile p) {
        return CloudKind.cloudWeights(p);
    }

    // ================================================================ access
    /** The finished index, derived on first use (thread-safe). */
    public Built built() {
        Built b = this.built;
        if (b == null) {
            synchronized (this) {
                b = this.built;
                if (b == null) {
                    b = this.build();
                    this.built = b;
                }
            }
        }
        return b;
    }

    public Map<String, Integer> counts() {
        return this.built().counts;
    }

    /** Every cell of the plane in pass order (tests). */
    public List<Cell> allCells() {
        List<Cell> out = new ArrayList<>();
        for (List<Cell> l : this.built().byChunk.values()) {
            out.addAll(l);
        }
        return out;
    }

    /** Every cloud block of the plane (tests). */
    public List<Cell> cloudCells() {
        List<Cell> out = new ArrayList<>();
        for (List<Cell> l : this.built().cloudsByChunk.values()) {
            out.addAll(l);
        }
        return out;
    }

    /** The planned cloud bodies (tests). */
    public List<CloudBody> cloudBodies() {
        return this.built().bodies;
    }

    /** The cells that land in a chunk, in pass order. */
    public List<Cell> cellsIn(int chunkX, int chunkZ) {
        List<Cell> l = this.built().byChunk.get(key(chunkX, chunkZ));
        return l == null ? List.of() : l;
    }

    /** Ravine depth (blocks cut from the ground top) at a column and its floor kind (0 none, 1 water, 2 lava); null outside every ravine. */
    @Nullable
    public int[] ravineAt(int x, int z) {
        return this.built().ravine.get(key(x, z));
    }

    private static long key(int a, int b) {
        return ((long) a << 32) ^ (b & 0xFFFFFFFFL);
    }

    // ================================================================ painting
    /**
     * Draws this plane's finished passes into one chunk, in the original's order: ravines (carved from the ground top, with their floor), the cloud pass
     * ({@link #paintClouds}, empty until H7-3b), then the surface, underground and fossil blocks in the order they were planned.
     */
    public void paint(ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        Built b = this.built();
        if (!b.ravine.isEmpty()) {
            this.paintRavines(chunk, mp, b);
        }
        this.paintClouds(chunk, mp);
        List<Cell> cells = b.byChunk.get(key(cp.x, cp.z));
        if (cells != null) {
            for (Cell c : cells) {
                chunk.setBlockState(mp.set(c.x, c.y, c.z), FeatureStates.state(c.key), false);
            }
        }
    }

    /** The ten cloud kinds are drawn here, between the ravines and the surface features (the original's call order), into air only. */
    protected void paintClouds(ChunkAccess chunk, BlockPos.MutableBlockPos mp) {
        List<Cell> cells = this.built().cloudsByChunk.get(key(chunk.getPos().x, chunk.getPos().z));
        if (cells == null) {
            return;
        }
        for (Cell c : cells) {
            mp.set(c.x, c.y, c.z);
            if (chunk.getBlockState(mp).isAir()) {
                chunk.setBlockState(mp, FeatureStates.state(c.key), false);
            }
        }
    }

    private void paintRavines(ChunkAccess chunk, BlockPos.MutableBlockPos mp, Built b) {
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = minX + lx;
                int z = minZ + lz;
                int[] rv = b.ravine.get(key(x, z));
                if (rv == null) {
                    continue;
                }
                PlanePlan.Column c = this.plan.column(x, z);
                if (c == null || this.plan.layers.get(c.surfaceLayer()).block().equals("minecraft:water")) {
                    continue;
                }
                int low = c.surface() - rv[0] + 1;
                for (int y = Math.max(1, low); y <= Math.min(254, c.surface() + 6); y++) {
                    chunk.setBlockState(mp.set(x, y, z), air, false);
                }
                if (rv[1] != 0 && low >= 1 && low <= 254) {
                    chunk.setBlockState(mp.set(x, low, z), FeatureStates.state(rv[1] == 1 ? "water" : "lava"), false);
                }
            }
        }
    }

    // ================================================================ build
    private Built build() {
        Built b = new Built();
        Map<String, Integer> n = b.counts;
        for (String k : new String[] {"ravines", "ravine_spikes", "eyes", "bone_piles", "ribcages", "spike_patches", "crystal_clusters", "flesh_lumps", "dust_drifts",
                "geodes", "deep_crystals", "bone_beds", "spiked_caves", "cave_eyes", "fossil_fragments", "cloud_bodies", "cloud_blocks"}) {
            n.put(k, 0);
        }
        this.ravines(b);
        this.clouds(b);
        this.surface(b);
        this.underground(b);
        this.fossils(b);
        return b;
    }

    // ---------------------------------------------------------------- helpers
    private double f(String t) {
        return this.p.f(t);
    }

    private boolean inShellAndOutsidePad(int x, int y, int z) {
        double dx = x;
        double dy = y - PlanePlan.Y;
        double dz = z - this.cz;
        double lim = this.radius - 1.5;
        if (dx * dx + dy * dy + dz * dz >= lim * lim) {
            return false;
        }
        return !(Math.abs(x) <= PAD_CLEAR && Math.abs(z - this.cz) <= PAD_CLEAR);
    }

    private void add(Built b, List<Cell> local, int ox, int oy, int oz) {
        for (Cell c : local) {
            int x = ox + c.x;
            int y = oy + c.y;
            int z = oz + c.z;
            if (y < 1 || y > 254 || !this.inShellAndOutsidePad(x, y, z)) {
                continue;
            }
            b.byChunk.computeIfAbsent(key(x >> 4, z >> 4), k -> new ArrayList<>()).add(new Cell(x, y, z, c.key));
            b.cells++;
        }
    }

    private void addOne(Built b, int x, int y, int z, String k) {
        this.add(b, List.of(new Cell(0, 0, 0, k)), x, y, z);
    }

    private void count(Built b, String k) {
        b.counts.merge(k, 1, Integer::sum);
    }

    private Random rngAt(int x, int z, int salt) {
        long h = this.plan.seed + x * 73856093L + z * 19349663L + salt * 83492791L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return new Random(h);
    }

    private static <T> T pickWeighted(Map<T, Double> w, Random rnd, T fallback) {
        double sum = 0.0;
        for (double v : w.values()) {
            sum += v;
        }
        if (sum <= 0.0) {
            return fallback;
        }
        double r = rnd.nextDouble() * sum;
        T last = fallback;
        for (Map.Entry<T, Double> e : w.entrySet()) {
            r -= e.getValue();
            last = e.getKey();
            if (r <= 0.0) {
                return last;
            }
        }
        return last;
    }

    /** Spike type of a patch: metal = Metal + 0.5 Mechanism, wooden = Tree + 0.5 Plant, tooth = Beast + 0.5 Hunger + 0.5 Flesh; metal when none. */
    private String pickSpike(Random rnd) {
        Map<String, Double> w = new LinkedHashMap<>();
        w.put("spike_metal", this.f(Terms.METAL) + 0.5 * this.f(Terms.MECHANISM));
        w.put("spike_wood", this.f(Terms.TREE) + 0.5 * this.f(Terms.PLANT));
        w.put("spike_tooth", this.f(Terms.BEAST) + 0.5 * this.f(Terms.HUNGER) + 0.5 * this.f(Terms.FLESH));
        return pickWeighted(w, rnd, "spike_metal");
    }

    /** One crystal colour: an aspect of the plane drawn by its share, then the dye nearest to that aspect's colour. */
    private String crystalColour(Random rnd) {
        Map<String, Double> w = new LinkedHashMap<>();
        List<String> keys = new ArrayList<>(this.p.fractions().keySet());
        keys.sort(null);
        for (String k : keys) {
            w.put(k, this.p.f(k));
        }
        String term = pickWeighted(w, rnd, Terms.CRYSTAL);
        int rgb = 0x80FFFF;
        for (int i = 0; i < TERM_NAMES.length; i++) {
            if (TERM_NAMES[i].equals(term)) {
                rgb = TERM_COLOURS[i];
            }
        }
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int bl = rgb & 255;
        int best = 0;
        long bestD = Long.MAX_VALUE;
        for (int i = 0; i < DYE_RGB.length; i++) {
            long d = sq(DYE_RGB[i][0] - r) + sq(DYE_RGB[i][1] - g) + sq(DYE_RGB[i][2] - bl);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return "crystal_" + DYE_NAMES[best];
    }

    private static long sq(int v) {
        return (long) v * v;
    }

    /** The top solid block of a column as the passes see it: the lake floor under a water layer, minus a ravine's cut; null outside the plane. */
    @Nullable
    public Integer groundTop(int x, int z) {
        return this.groundTop(x, z, this.built().ravine);
    }

    @Nullable
    private Integer groundTop(int x, int z, Map<Long, int[]> ravine) {
        PlanePlan.Column c = this.plan.column(x, z);
        if (c == null) {
            return null;
        }
        boolean wet = this.plan.layers.get(c.surfaceLayer()).block().equals("minecraft:water");
        int g = c.lower();
        int top = c.surface();
        if (wet) {
            g = c.lower() - 1;
            for (int i = 0; i < c.tops().length; i++) {
                if (!this.plan.layers.get(i).block().equals("minecraft:water")) {
                    g = Math.max(g, c.tops()[i]);
                }
            }
            top = g;
        } else {
            int[] rv = ravine.get(key(x, z));
            if (rv != null) {
                top = c.surface() - rv[0];
            }
        }
        return top < 2 ? null : Integer.valueOf(top);
    }

    // ================================================================ 1. ravines
    private void ravines(Built b) {
        double r = ravineScore(this.p);
        int count = ravineCount(this.p, this.radius);
        int floor = this.f(Terms.WATER) >= 0.1 ? 1 : this.f(Terms.FIRE) >= 0.15 ? 2 : 0;
        int R = this.radius;
        int noise = this.plan.noise;
        for (int i = 0; i < count; i++) {
            Random rnd = new Random(this.plan.seed ^ (S_RAVINE * 1000003L + i * 7919L));
            double a = rnd.nextDouble() * 2 * Math.PI;
            double d = 8 + rnd.nextDouble() * (0.7 * R - 8);
            double x = d * Math.cos(a);
            double z = d * Math.sin(a);
            double hd = rnd.nextDouble() * 2 * Math.PI;
            double length = R * (0.4 + rnd.nextDouble() * 0.5);
            double w = 1 + 3 * r;
            double depth = 6 + r * R * 0.4;
            int steps = (int) length;
            for (int s = 0; s < steps; s++) {
                double t = s / (double) steps;
                double taper = Math.pow(Math.sin(Math.PI * t), 0.5);
                double ww = Math.max(1.0, w * taper + 0.5);
                for (int dx = -5; dx <= 5; dx++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        double q = Math.hypot(dx, dz);
                        if (q > ww) {
                            continue;
                        }
                        int cx = (int) Math.round(x) + dx;
                        int rz = (int) Math.round(z) + dz;
                        if (cx * cx + rz * rz < 36 || cx * cx + rz * rz > (R - 6) * (R - 6)) {
                            continue;
                        }
                        double dep = depth * taper * (1 - q / (ww + 0.5));
                        double lim = Math.sqrt(Math.max(0, (R - 4) * (R - 4) - cx * cx - rz * rz));
                        dep = Math.min(dep, lim);
                        int di = (int) Math.round(dep);
                        long k = key(cx, rz + this.cz);
                        int[] old = b.ravine.get(k);
                        if (di >= 1 && (old == null || di > old[0])) {
                            b.ravine.put(k, new int[] {di, q < 1.2 ? floor : 0});
                        }
                    }
                }
                if (s % 4 == 0) {
                    hd += (rnd.nextDouble() - 0.5) * noise / 100.0;
                }
                x += Math.cos(hd);
                z += Math.sin(hd);
            }
            this.count(b, "ravines");
        }
        if (this.f(Terms.TRAP) > 0) {
            // a spike on one floor cell in six (type as in section 3); drawn from a position hash so it is the same in every chunk order
            List<Map.Entry<Long, int[]>> list = new ArrayList<>(b.ravine.entrySet());
            list.sort(Map.Entry.comparingByKey());
            for (Map.Entry<Long, int[]> e : list) {
                int[] rv = e.getValue();
                int x = (int) (e.getKey() >> 32);
                int z = (int) (long) e.getKey();
                if (rv[1] == 0 && rv[0] > 4 && this.plan.u(x, 0, z, S_RAVINE_SPIKE) < 1.0 / 6.0) {
                    Integer t = this.groundTop(x, z, b.ravine);
                    if (t != null) {
                        this.addOne(b, x, t + 1, z, this.pickSpike(this.rngAt(x, z, S_RAVINE_SPIKE)) + "@up");
                        this.count(b, "ravine_spikes");
                    }
                }
            }
        }
    }

    // ================================================================ 2. clouds
    /**
     * Cloud bodies (stub-generation doc section 2): {@link CloudRules#bodyCount} of them (cap 24), each of one kind drawn by weight, a flat two-layer blob
     * at {@code 0.25 R} to {@code 0.55 R} above the centre, kept at least 4 blocks inside the shell. User answer: dangerous kinds may form anywhere, over the
     * arrival pad too, so there is no pad exclusion; water-topped planes get clouds as well.
     */
    private void clouds(Built b) {
        Map<CloudKind, Double> weights = cloudWeights(this.p);
        if (weights.isEmpty()) {
            return;
        }
        double sum = 0.0;
        for (double w : weights.values()) {
            sum += w;
        }
        int R = this.radius;
        int count = CloudRules.bodyCount(R, sum, true);
        boolean stormy = this.f(Terms.WEATHER) >= 0.2;
        for (int i = 0; i < count; i++) {
            Random rnd = new Random(this.plan.seed ^ (S_CLOUD * 1000003L + i * 7919L));
            CloudKind kind = pickWeighted(weights, rnd, CloudKind.MUNDANE);
            List<int[]> shape = CloudRules.bodyShape(rnd, stormy);
            int span = 0;
            for (int[] c : shape) {
                span = Math.max(span, Math.max(Math.abs(c[0]), Math.abs(c[2])));
            }
            int lo = CloudRules.altitudeLow(R);
            int hi = CloudRules.altitudeHigh(R);
            int dy = lo + rnd.nextInt(Math.max(1, hi - lo + 1));
            double reach = R - 4.0 - span * 1.5 - 1.0;
            // keep the blob's far corner inside the shell: lower the altitude if it cannot fit
            while (dy > 2 && reach * reach - (double) dy * dy < 0.0) {
                dy--;
            }
            double hmax = Math.sqrt(Math.max(0.0, reach * reach - (double) dy * dy));
            double a = rnd.nextDouble() * 2 * Math.PI;
            double d = hmax * Math.sqrt(rnd.nextDouble());
            int ox = (int) Math.round(d * Math.cos(a));
            int oz = this.cz + (int) Math.round(d * Math.sin(a));
            int oy = PlanePlan.Y + dy;
            int placed = 0;
            double lim = R - 4.0;
            for (int[] c : shape) {
                int x = ox + c[0];
                int y = oy + c[1];
                int z = oz + c[2];
                double ex = x;
                double ey = y - PlanePlan.Y;
                double ez = z - this.cz;
                if (y < 1 || y > 254 || ex * ex + ey * ey + ez * ez > lim * lim) {
                    continue;
                }
                b.cloudsByChunk.computeIfAbsent(key(x >> 4, z >> 4), k -> new ArrayList<>()).add(new Cell(x, y, z, kind.blockName()));
                placed++;
            }
            if (placed > 0) {
                b.bodies.add(new CloudBody(kind, ox, oy, oz, placed));
                this.count(b, "cloud_bodies");
                b.counts.merge("cloud_blocks", placed, Integer::sum);
            }
        }
    }

    // ================================================================ 3. surface features
    private void surface(Built b) {
        double e = eyeDriver(this.p);
        double bone = boneDriver(this.p);
        double k = spikeDriver(this.p);
        double c = this.f(Terms.CRYSTAL);
        double fl = fleshDriver(this.p);
        double d = dustDriver(this.p, this.plan.life);
        double lim = Math.pow(0.9 * this.radius, 2);
        boolean any = e > 0 || bone > 0 || k > 0 || c > 0 || fl > 0 || d > 0;
        if (!any) {
            return;
        }
        double pe = e / 40;
        double pb = bone / 40;
        double pr = bone >= 0.2 ? bone / 2000 : 0.0;
        double pk = k / 300;
        double pc = c / 60;
        double pf = fl / 100;
        double pd = d / 400;
        for (int x = -this.radius; x <= this.radius; x++) {
            for (int rz = -this.radius; rz <= this.radius; rz++) {
                if (x * x + rz * rz > lim || (Math.abs(x) <= 4 && Math.abs(rz) <= 4)) {
                    continue;
                }
                int z = rz + this.cz;
                boolean hit = this.plan.u(x, 0, z, S_ROLL) < pe || this.plan.u(x, 0, z, S_ROLL + 1) < pb || this.plan.u(x, 0, z, S_ROLL + 2) < pr
                        || this.plan.u(x, 0, z, S_ROLL + 3) < pk || this.plan.u(x, 0, z, S_ROLL + 4) < pc || this.plan.u(x, 0, z, S_ROLL + 5) < pf
                        || this.plan.u(x, 0, z, S_ROLL + 6) < pd;
                if (!hit) {
                    continue;
                }
                Integer tt = this.groundTop(x, z, b.ravine);
                if (tt == null) {
                    continue;
                }
                int t = tt;
                if (this.plan.u(x, 0, z, S_ROLL) < pe) {
                    this.add(b, shapeEyes(this.rngAt(x, z, S_SURFACE)), x, t + 1, z);
                    this.count(b, "eyes");
                }
                if (this.plan.u(x, 0, z, S_ROLL + 1) < pb) {
                    this.add(b, shapeBonePile(this.rngAt(x, z, S_SURFACE + 1)), x, t, z);
                    this.count(b, "bone_piles");
                }
                if (this.plan.u(x, 0, z, S_ROLL + 2) < pr) {
                    Random rnd = this.rngAt(x, z, S_SURFACE + 2);
                    this.add(b, shapeRibcage(rnd, this.f(Terms.BEAST) > 0, rnd.nextDouble() < 0.5), x, t + 1, z);
                    this.count(b, "ribcages");
                }
                if (this.plan.u(x, 0, z, S_ROLL + 3) < pk) {
                    Random rnd = this.rngAt(x, z, S_SURFACE + 3);
                    String kind = this.pickSpike(rnd);
                    for (Cell sc : shapeSpikePatch(rnd, kind)) {
                        Integer tn = this.groundTop(x + sc.x, z + sc.z, b.ravine);
                        if (tn != null) {
                            this.addOne(b, x + sc.x, tn + 1, z + sc.z, sc.key + "@up");
                        }
                    }
                    this.count(b, "spike_patches");
                }
                if (this.plan.u(x, 0, z, S_ROLL + 4) < pc) {
                    Random rnd = this.rngAt(x, z, S_SURFACE + 4);
                    this.add(b, shapeSpires(rnd, this.crystalColour(rnd), c >= 0.25), x, t + 1, z);
                    this.count(b, "crystal_clusters");
                }
                if (this.plan.u(x, 0, z, S_ROLL + 5) < pf) {
                    this.add(b, shapeFlesh(this.rngAt(x, z, S_SURFACE + 5)), x, t + 1, z);
                    this.count(b, "flesh_lumps");
                }
                if (this.plan.u(x, 0, z, S_ROLL + 6) < pd) {
                    for (Cell sc : shapeDust(this.rngAt(x, z, S_SURFACE + 6))) {
                        Integer tn = this.groundTop(x + sc.x, z + sc.z, b.ravine);
                        if (tn != null) {
                            this.addOne(b, x + sc.x, tn + sc.y + 1, z + sc.z, sc.key);
                        }
                    }
                    this.count(b, "dust_drifts");
                }
            }
        }
    }

    // ================================================================ 4. underground features
    @Nullable
    private int[] solidPoint(Random rnd, int ymax) {
        int R = this.radius;
        for (int i = 0; i < 200; i++) {
            int x = rnd.nextInt(2 * R) - R;
            int y = PlanePlan.Y - R + rnd.nextInt(Math.max(1, ymax - (PlanePlan.Y - R)));
            int rz = rnd.nextInt(2 * R) - R;
            if (x * x + (y - PlanePlan.Y) * (y - PlanePlan.Y) + rz * rz >= (R - 9) * (R - 9)) {
                continue;
            }
            PlanePlan.Column c = this.plan.column(x, rz + this.cz);
            if (c == null || y >= c.surface() - 8 || y <= c.lower() + 2) {
                continue;
            }
            boolean cave = false;
            for (PlanePlan.Cave cv : this.plan.caves) {
                if (this.plan.carves(cv, x, y, rz + this.cz)) {
                    cave = true;
                    break;
                }
            }
            if (!cave) {
                return new int[] {x, y, rz + this.cz};
            }
        }
        return null;
    }

    private void underground(Built b) {
        int R = this.radius;
        double c = this.f(Terms.CRYSTAL);
        double deepY = PlanePlan.Y - R / 2.0;
        // the plan's caves lie within R/2 of the top (the original's cave box), so "below 128 - R/2" never holds for a cave: the lower half of that band counts as deep
        double caveDeepY = PlanePlan.Y - R / 4.0;
        int geodes = geodeCount(this.p, R);
        for (int i = 0; i < geodes; i++) {
            Random rnd = new Random(this.plan.seed ^ (S_GEODE * 1000003L + i * 104729L));
            int[] pt = this.solidPoint(rnd, 120);
            if (pt != null) {
                boolean core = this.f(Terms.LIGHT) + this.f(Terms.EXCHANGE) + this.f(Terms.ENERGY) > 0 || pt[1] < deepY;
                this.add(b, shapeGeode(rnd, this.crystalColour(rnd), core), pt[0], pt[1], pt[2]);
                this.count(b, "geodes");
            }
        }
        double bone = boneDriver(this.p);
        int beds = bone >= 0.1 ? (int) Math.round(bone * R / 8.0) : 0;
        for (int i = 0; i < beds; i++) {
            Random rnd = new Random(this.plan.seed ^ (S_BED * 1000003L + i * 104729L));
            int[] pt = this.solidPoint(rnd, 118);
            if (pt != null) {
                this.add(b, shapeBoneBed(rnd), pt[0], pt[1], pt[2]);
                this.count(b, "bone_beds");
            }
        }
        double k = spikeDriver(this.p);
        double dc = deepDriver(this.p);
        double eyes = this.f(Terms.SENSES) * (1 + this.f(Terms.DARKNESS));
        if (k <= 0 && dc <= 0 && eyes <= 0) {
            return;
        }
        for (PlanePlan.Cave cave : this.plan.caves) {
            Random rnd = new Random(cave.sub() ^ (S_CAVE * 1000003L));
            List<int[]> floors = new ArrayList<>(); // {x, y, z} floor cells: carved, solid below, under the ground top
            List<int[]> ceils = new ArrayList<>();
            this.caveSurfaces(cave, floors, ceils);
            if (floors.isEmpty()) {
                continue;
            }
            if (k > 0 && rnd.nextDouble() < Math.min(1.0, 2 * k)) {
                String kind = this.pickSpike(rnd);
                for (int[] f : floors) {
                    if (rnd.nextDouble() < 1 / 6.0) {
                        this.addOne(b, f[0], f[1], f[2], kind + "@up");
                    }
                }
                for (int[] f : ceils) {
                    if (rnd.nextDouble() < 1 / 6.0) {
                        this.addOne(b, f[0], f[1], f[2], kind + "@down");
                    }
                }
                this.count(b, "spiked_caves");
            }
            if (dc > 0 && cave.y0() < caveDeepY && rnd.nextDouble() < Math.min(1.0, 3 * dc)) {
                int n = 1 + rnd.nextInt(4);
                for (int i = 0; i < n; i++) {
                    int[] f = floors.get(rnd.nextInt(floors.size()));
                    int h = 1 + rnd.nextInt(3);
                    for (int y = 0; y < h; y++) {
                        this.addOne(b, f[0], f[1] + y, f[2], "deep");
                    }
                    this.count(b, "deep_crystals");
                }
            }
            if (eyes > 0 && rnd.nextDouble() < Math.min(1.0, 4 * eyes)) {
                int[] f = floors.get(rnd.nextInt(floors.size()));
                this.add(b, shapeEyes(rnd), f[0], f[1], f[2]);
                this.count(b, "cave_eyes");
            }
        }
    }

    /** The floor cells (carved, solid below) and ceiling cells (carved, solid above) of a cave, found once per call from its carve function. */
    private void caveSurfaces(PlanePlan.Cave cave, List<int[]> floors, List<int[]> ceils) {
        int y0 = Math.max(cave.y0(), 2);
        int y1 = Math.min(cave.y0() + 16, 253);
        int h = y1 - y0 + 2;
        for (int x = cave.x0(); x < cave.x0() + cave.xs(); x++) {
            for (int z = cave.z0(); z < cave.z0() + cave.zs(); z++) {
                PlanePlan.Column col = this.plan.column(x, z);
                if (col == null) {
                    continue;
                }
                boolean[] carved = new boolean[h];
                boolean any = false;
                for (int y = y0 - 1; y <= y1; y++) {
                    boolean cv = this.plan.carves(cave, x, y, z);
                    carved[y - (y0 - 1)] = cv;
                    any |= cv;
                }
                if (!any) {
                    continue;
                }
                for (int y = y0; y < y1; y++) {
                    int i = y - (y0 - 1);
                    if (!carved[i]) {
                        continue;
                    }
                    if (!carved[i - 1] && y - 1 >= Math.max(1, col.lower()) && y < col.surface()) {
                        floors.add(new int[] {x, y, z});
                    }
                    if (!carved[i + 1] && y + 1 <= col.surface() - 1) {
                        ceils.add(new int[] {x, y, z});
                    }
                }
            }
        }
    }

    // ================================================================ 5. fossils
    private void fossils(Built b) {
        int n = fossilFragments(this.p, this.radius, this.plan.seed);
        Random rnd = new Random(this.plan.seed ^ (S_FOSSIL * 1000003L));
        for (int i = 0; i < n; i++) {
            String kind = new String[] {"ribs", "ribs", "spine", "tusk"}[rnd.nextInt(4)];
            double ang = rnd.nextDouble() * 2 * Math.PI;
            int R = this.radius;
            int y = PlanePlan.Y - (int) (R * (0.25 + rnd.nextDouble() * 0.35));
            double rh = Math.sqrt((double) R * R - (double) (y - PlanePlan.Y) * (y - PlanePlan.Y)) - 3;
            double ox = rh * Math.cos(ang);
            double oz = rh * Math.sin(ang);
            for (Cell c : shapeLeviathan(rnd, R, kind)) {
                double wx = ox - c.x * Math.cos(ang) - c.z * Math.sin(ang);
                double wz = oz - c.x * Math.sin(ang) + c.z * Math.cos(ang);
                this.addOne(b, (int) Math.round(wx), y + c.y, (int) Math.round(wz) + this.cz, "fossil");
            }
            this.count(b, "fossil_fragments");
        }
    }

    // ================================================================ shapes (local cells; key "air" carves)
    private static Cell cell(int x, int y, int z, String k) {
        return new Cell(x, y, z, k);
    }

    static List<Cell> shapeEyes(Random rnd) {
        List<Cell> cells = new ArrayList<>();
        cells.add(cell(0, 0, 0, "eye"));
        int extra = rnd.nextInt(3);
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}};
        for (int i = 0; i < extra; i++) {
            Cell o = cells.get(rnd.nextInt(cells.size()));
            int[] d = dirs[rnd.nextInt(dirs.length)];
            cells.add(cell(o.x + d[0], o.y + d[1], o.z + d[2], "eye"));
        }
        return cells;
    }

    static List<Cell> shapeBonePile(Random rnd) {
        int sx = rnd.nextBoolean() ? 1 : -1;
        int sz = rnd.nextBoolean() ? 1 : -1;
        int k = rnd.nextInt(3);
        List<Cell> cells = new ArrayList<>();
        cells.add(cell(0, 0, 0, "bone"));
        if (k >= 1) {
            cells.add(cell(sx, 0, 0, "bone"));
        }
        if (k >= 2) {
            cells.add(cell(0, 0, sz, "bone"));
        }
        return cells;
    }

    static List<Cell> shapeRibcage(Random rnd, boolean big, boolean alongX) {
        int hw = big ? 3 : 2;
        int h = big ? 5 : 4;
        List<Cell> cells = new ArrayList<>();
        int ribs = 3 + rnd.nextInt(3);
        for (int i = 0; i < ribs; i++) {
            int a = i * 2;
            for (int s = -1; s <= 1; s += 2) {
                for (int y = 0; y < h; y++) {
                    cells.add(cell(s * hw, y, a, "bone"));
                }
                cells.add(cell(s * (hw - 1), h, a, "bone"));
            }
            cells.add(cell(0, -1, a, "bone"));
            cells.add(cell(0, -1, a + 1, "bone"));
        }
        if (alongX) {
            List<Cell> sw = new ArrayList<>();
            for (Cell c : cells) {
                sw.add(cell(c.z, c.y, c.x, c.key));
            }
            return sw;
        }
        return cells;
    }

    static List<Cell> shapeSpikePatch(Random rnd, String kind) {
        Set<Cell> cells = new LinkedHashSet<>();
        if (kind.equals("spike_tooth")) {
            for (int a = 0; a < 16; a++) {
                cells.add(cell((int) Math.rint(3 * Math.cos(a * Math.PI / 8)), 0, (int) Math.rint(3 * Math.sin(a * Math.PI / 8)), kind));
            }
        } else {
            int r = 2 + rnd.nextInt(2);
            for (int x = -r; x <= r; x++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + z * z <= r * r && rnd.nextDouble() < 0.5) {
                        cells.add(cell(x, 0, z, kind));
                    }
                }
            }
        }
        return new ArrayList<>(cells);
    }

    static List<Cell> shapeSpires(Random rnd, String colour, boolean tall) {
        List<Cell> cells = new ArrayList<>();
        int n = 1 + rnd.nextInt(3);
        for (int i = 0; i < n; i++) {
            int x = rnd.nextInt(5) - 2;
            int z = rnd.nextInt(5) - 2;
            int h = 2 + rnd.nextInt(4) + (tall ? 2 : 0);
            for (int y = 0; y < h; y++) {
                cells.add(cell(x, y, z, colour));
            }
            cells.add(cell(x + (rnd.nextBoolean() ? 1 : -1), 0, z, colour));
        }
        return cells;
    }

    static List<Cell> shapeFlesh(Random rnd) {
        int w = 2 + rnd.nextInt(2);
        int h = 1 + rnd.nextInt(2);
        List<Cell> cells = new ArrayList<>();
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                for (int z = 0; z < 2; z++) {
                    if (!(y == h - 1 && h > 1 && x == w - 1)) {
                        cells.add(cell(x, y, z, "flesh"));
                    }
                }
            }
        }
        return cells;
    }

    /** Dust drift: an oval, one block thick (local y -1), two at the middle (y 0 as well); the caller puts local y -1 on the top block. */
    static List<Cell> shapeDust(Random rnd) {
        int a = 3 + rnd.nextInt(4);
        int b = 3 + rnd.nextInt(4);
        List<Cell> cells = new ArrayList<>();
        for (int x = -a; x <= a; x++) {
            for (int z = -b; z <= b; z++) {
                double q = (double) x * x / ((double) a * a) + (double) z * z / ((double) b * b);
                if (q <= 1) {
                    cells.add(cell(x, -1, z, "dust"));
                    if (q < 0.3) {
                        cells.add(cell(x, 0, z, "dust"));
                    }
                }
            }
        }
        return cells;
    }

    static List<Cell> shapeGeode(Random rnd, String colour, boolean deep) {
        int r = 3 + rnd.nextInt(3);
        List<Cell> cells = new ArrayList<>();
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d <= r - 1) {
                        boolean inner = d > r - 2 && rnd.nextDouble() < 0.25;
                        cells.add(cell(x, y, z, inner ? colour : "air"));
                    } else if (d <= r) {
                        cells.add(cell(x, y, z, colour));
                    }
                }
            }
        }
        if (deep) {
            int n = 3 + rnd.nextInt(5);
            for (int i = 0; i < n; i++) {
                int x = rnd.nextInt(3) - 1;
                int z = rnd.nextInt(3) - 1;
                cells.add(cell(x, -r + 1, z, "deep"));
                if (rnd.nextDouble() < 0.4) {
                    cells.add(cell(x, -r + 2, z, "deep"));
                }
            }
        }
        return cells;
    }

    static List<Cell> shapeBoneBed(Random rnd) {
        int a = 4 + rnd.nextInt(5);
        int b = 4 + rnd.nextInt(5);
        List<Cell> cells = new ArrayList<>();
        for (int x = -a; x <= a; x++) {
            for (int z = -b; z <= b; z++) {
                if ((double) x * x / ((double) a * a) + (double) z * z / ((double) b * b) <= 1 && rnd.nextDouble() < 0.85) {
                    cells.add(cell(x, 0, z, "bone"));
                }
            }
        }
        return cells;
    }

    /** Local frame: +x points to the plane's centre, z runs along the shell, y up; the origin is 2 blocks inside the shell. */
    static List<Cell> shapeLeviathan(Random rnd, int R, String kind) {
        Set<Cell> cells = new LinkedHashSet<>();
        int thick = R >= 96 ? 2 : 1;
        switch (kind) {
            case "ribs" -> {
                int ribs = 3 + rnd.nextInt(4);
                for (int i = 0; i < ribs; i++) {
                    int z0 = (i - 2) * 4;
                    int rr = 6 + rnd.nextInt(7);
                    for (int t = 0; t <= 150; t += 3) {
                        double a = Math.toRadians(t);
                        double x = rr - rr * Math.cos(a);
                        double y = rr * Math.sin(a) * 1.15;
                        for (int q = 0; q < thick; q++) {
                            cells.add(cell((int) Math.rint(x) - 3, (int) Math.rint(y), z0 + q, "fossil"));
                        }
                    }
                    for (int dx = -3; dx <= -2; dx++) {
                        for (int dy = -1; dy <= 0; dy++) {
                            for (int dz = 0; dz <= 1; dz++) {
                                cells.add(cell(dx, dy, z0 + dz, "fossil"));
                            }
                        }
                    }
                }
            }
            case "spine" -> {
                for (int i = -5; i <= 5; i++) {
                    int sag = (int) Math.rint(0.04 * i * i);
                    for (int dx = 0; dx <= 1; dx++) {
                        for (int dy = 0; dy <= 1; dy++) {
                            cells.add(cell(dx - 1, dy + sag, i * 3, "fossil"));
                            cells.add(cell(dx - 1, dy + sag, i * 3 + 1, "fossil"));
                        }
                    }
                    if (i % 2 == 0) {
                        for (int y = 2; y <= 4; y++) {
                            cells.add(cell(-1, y + sag, i * 3, "fossil"));
                        }
                    }
                }
            }
            default -> {
                int n = 8 + rnd.nextInt(9);
                for (int i = 0; i < n * 2; i++) {
                    double t = i / (n * 2.0);
                    double x = t * n * 0.9 - 3;
                    double y = n * 0.5 * Math.sin(t * Math.PI * 0.7);
                    int w = t < 0.5 ? 2 : 1;
                    for (int dz = 0; dz < w; dz++) {
                        for (int dy = 0; dy < w; dy++) {
                            cells.add(cell((int) Math.rint(x), (int) Math.rint(y) + dy, dz, "fossil"));
                        }
                    }
                }
            }
        }
        return new ArrayList<>(cells);
    }
}
