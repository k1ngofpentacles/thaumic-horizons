package dev.movingcastle.thaumichorizons.planar.plane;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * The generator of one pocket plane as pure functions of its record: {@link #of} derives and caches the plan (never saved), {@link #paint} draws
 * only what intersects one chunk. Everything random comes from hashes of the plane seed and the position or from a {@link Random} seeded by the
 * plane seed, so a plane is identical however its chunks are generated, in any order, and no state crosses chunks.
 *
 * <p>Passes (the original's order): layers (with surface dressing), caves, pockets, rings, the boundary shell, the arrival pad and the exit vortex.
 * Ravines, clouds, surface and underground features and fossils are H7-3 (stubs: {@link #paintLater}).
 */
public final class PlanePlan {
    public static final int Y = PlaneMath.CENTRE_Y;
    private static final Map<PlaneRecord.GenKey, PlanePlan> CACHE = Collections.synchronizedMap(new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<PlaneRecord.GenKey, PlanePlan> eldest) {
            return this.size() > 16;
        }
    });

    // salts for position hashes
    private static final int S_NOISE = 11;
    private static final int S_LILY = 21;
    private static final int S_CROP = 22;
    private static final int S_CROPKIND = 23;
    private static final int S_TREE = 24;
    private static final int S_TREEKIND = 25;
    private static final int S_FLOWER = 26;
    private static final int S_FLOWERKIND = 27;
    private static final int S_SAND = 28;
    private static final int S_PILLAR = 29;
    private static final int S_PEDESTAL = 30;
    private static final int S_FIBRE = 31;
    private static final int S_BRAIN = 32;
    private static final int S_BRAINDIR = 33;
    private static final int S_SKIRT = 37; // unused: young clumps have no flesh skirt
    private static final int S_MUSH = 38;
    private static final String FLESH_BLOCK = "thaumaturge:flesh_block";
    private static final int S_CAVEDRESS = 34;
    private static final int S_CAVEPICK = 35;
    private static final int S_CAVEGREED = 36;
    private static final int S_CRIT = 40;

    public final PlaneRecord record;
    public final PlaneProfile profile;
    public final int radius;
    public final int cz;
    public final int noise;
    public final int life;
    public final String biome;
    public final boolean cold;
    public final long seed;
    public final List<PlaneMath.Layer> layers;
    public final List<Cave> caves;
    public final List<Pocket> pockets;
    public final List<String> rings;
    private final net.minecraft.world.level.levelgen.synth.PerlinNoise[] heightNoise;
    /** The crater's reference level (terrain surface at the centre + 1) and the pad's top block (ref - cut at the centre). */
    public final int ref;
    public final int padY;
    /** Flesh mounds: domes of flesh with an enclosed brain core, standing on the Flesh layer. */
    public final List<Mound> mounds;
    /** The middle stage of growth: larger brain clumps wrapped in flesh round the sides and base, the top still bare. */
    public final List<Mound> midMounds;
    private volatile List<Spawn> spawns;
    private volatile PlaneFeatures features;

    /** A cave: a noise blob in the box {@code [x0, x0 + xs) x [y0, y0 + 16) x [z0, z0 + zs)}. */
    public record Cave(int x0, int y0, int z0, int xs, int zs, long sub) {
    }

    /** An ore pocket: footprint {@code xs x zs} with a noise-thick body around {@code y}. */
    public record Pocket(int x0, int y, int z0, int xs, int zs, String block, long sub) {
    }

    /** A creature candidate point (the plane spawns these when their chunk generates; the first 100 of the plan). */
    public record Spawn(String kind, int x, int y, int z) {
    }

    /** A flesh mound centred on a column: nominal radius r (3-6), height h above {@code baseY} (the highest ground under it, 2-5), lumpy by its sub-seed. */
    public record Mound(int cx, int cz, int baseY, int r, int h, long sub) {
    }

    /** One column of the layer stack: where the bowl starts, each layer's top, and which layer owns the surface. */
    public record Column(int lower, int[] tops, int surface, int surfaceLayer) {
    }

    private PlanePlan(PlaneRecord record) {
        this.record = record;
        this.profile = record.profile();
        this.radius = record.radius();
        this.cz = PlaneRecord.zCentre(record.id());
        this.seed = record.seed();
        this.noise = PlaneMath.noise(this.profile);
        this.life = PlaneMath.life(this.profile);
        this.biome = PlaneMath.biome(this.profile);
        this.cold = PlaneMath.coldBiome(this.biome);
        this.layers = List.copyOf(PlaneMath.layers(this.profile, this.radius, this.biome));
        this.rings = PlaneMath.rings(this.profile);
        this.caves = List.copyOf(this.planCaves());
        this.pockets = List.copyOf(this.planPockets());
        this.heightNoise = new net.minecraft.world.level.levelgen.synth.PerlinNoise[this.layers.size()];
        for (int i = 0; i < this.heightNoise.length; i++) {
            this.heightNoise[i] = net.minecraft.world.level.levelgen.synth.PerlinNoise.create(
                    net.minecraft.util.RandomSource.create(this.seed + i * 1013L), java.util.stream.IntStream.range(-5, 5));
        }
        Column centre = this.column(0, this.cz);
        this.ref = (centre == null ? Y : centre.surface) + 1;
        this.padY = this.ref - (int) DEPTH;
        this.mounds = List.copyOf(this.planMounds());
        this.midMounds = List.copyOf(this.planMid());
    }

    /** The cached plan of a record. */
    public static PlanePlan of(PlaneRecord record) {
        return CACHE.computeIfAbsent(record.genKey(), k -> new PlanePlan(record));
    }

    /** A plan that bypasses the cache (tests: a fresh derivation of an equal record must paint the same). */
    public static PlanePlan build(PlaneRecord record) {
        return new PlanePlan(record);
    }

    // ================================================================ hashing and noise
    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /** A uniform [0, 1) from the plane seed, a position and a salt. */
    public static double hash(long seed, int x, int y, int z, int salt) {
        long h = mix(seed ^ mix(x * 0x9E3779B97F4A7C15L + mix(y * 0xC2B2AE3D27D4EB4FL + mix(z * 0x165667B19E3779F9L + salt))));
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    double u(int x, int y, int z, int salt) {
        return hash(this.seed, x, y, z, salt);
    }

    private static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /** Value noise in [0, 1) with the given lattice scale. */
    static double noise2(long seed, double x, double z, int salt) {
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = smooth(x - x0);
        double fz = smooth(z - z0);
        return lerp(lerp(hash(seed, x0, 0, z0, salt), hash(seed, x0 + 1, 0, z0, salt), fx),
                lerp(hash(seed, x0, 0, z0 + 1, salt), hash(seed, x0 + 1, 0, z0 + 1, salt), fx), fz);
    }

    /** Three octaves of value noise, in [-1, 1]. */
    static double fbm2(long seed, double x, double z, int salt) {
        double v = 0.0;
        double amp = 1.0;
        double sum = 0.0;
        double f = 1.0;
        for (int o = 0; o < 3; o++) {
            v += noise2(seed, x * f, z * f, salt + o * 7) * amp;
            sum += amp;
            amp *= 0.5;
            f *= 2.0;
        }
        return (v / sum) * 2.0 - 1.0;
    }

    static double noise3(long seed, double x, double y, double z) {
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        int z0 = (int) Math.floor(z);
        double fx = smooth(x - x0);
        double fy = smooth(y - y0);
        double fz = smooth(z - z0);
        double a = lerp(lerp(hash(seed, x0, y0, z0, 3), hash(seed, x0 + 1, y0, z0, 3), fx), lerp(hash(seed, x0, y0, z0 + 1, 3), hash(seed, x0 + 1, y0, z0 + 1, 3), fx), fz);
        double b = lerp(lerp(hash(seed, x0, y0 + 1, z0, 3), hash(seed, x0 + 1, y0 + 1, z0, 3), fx),
                lerp(hash(seed, x0, y0 + 1, z0 + 1, 3), hash(seed, x0 + 1, y0 + 1, z0 + 1, 3), fx), fz);
        return lerp(a, b, fy);
    }

    // ================================================================ planning
    private List<Cave> planCaves() {
        List<Cave> out = new ArrayList<>();
        int n = PlaneMath.caveCount(this.radius, PlaneMath.solidity(this.profile));
        Random rnd = new Random(this.seed ^ 0xCA7E5L);
        int r15 = (int) ((float) this.radius * 1.5F);
        int r75 = (int) ((float) this.radius * 0.75F);
        int r05 = Math.max(1, (int) ((float) this.radius * 0.5F));
        for (int i = 0; i < n; i++) {
            int xs = rnd.nextInt(10) + 10;
            int zs = rnd.nextInt(10) + 10;
            int xo = rnd.nextInt(r15) - r75;
            int yo = -rnd.nextInt(r05);
            int zo = rnd.nextInt(r15) - r75;
            out.add(new Cave(xo - xs, Y + yo, this.cz + zo - zs, xs, zs, rnd.nextLong()));
        }
        return out;
    }

    private static final String[] POCKET_ORDER = {Terms.EARTH, Terms.FIRE, Terms.ORDER, Terms.AIR, Terms.WATER, Terms.ENTROPY, Terms.METAL, Terms.CRYSTAL,
            Terms.SOUL, Terms.MAGIC, Terms.AURA, Terms.ENERGY, Terms.TREE, Terms.FLESH, Terms.SENSES, Terms.MINE, Terms.TOOL, Terms.GREED, Terms.TAINT,
            Terms.POISON, Terms.EXCHANGE, Terms.MIND, Terms.MAN, Terms.HUNGER, Terms.CRAFT};
    private static final String[] INFUSED = {"aer", "ignis", "aqua", "terra", "ordo", "perditio"};

    private static String infused(int i) {
        return "thaumichorizons:infused_stone_" + INFUSED[i];
    }

    private List<Pocket> planPockets() {
        List<Pocket> out = new ArrayList<>();
        int n = PlaneMath.pocketCount(this.radius);
        Random rnd = new Random(this.seed ^ 0x90C4E7L);
        String block = null; // as the original, a roll that picks no aspect keeps the last material
        int r2 = Math.max(1, (int) ((float) this.radius * 2.0F));
        int r1 = Math.max(1, this.radius);
        for (int i = 0; i < n; i++) {
            float which = rnd.nextFloat();
            for (String term : POCKET_ORDER) {
                if (!this.profile.has(term)) {
                    continue;
                }
                float f = (float) this.profile.f(term);
                if (which <= f) {
                    block = this.pocketBlock(term, rnd);
                    break;
                }
                which -= f;
            }
            int xs = rnd.nextInt(3) + 1;
            int zs = rnd.nextInt(3) + 1;
            int xo = rnd.nextInt(r2) - r1;
            int yo = -rnd.nextInt(r1);
            int zo = rnd.nextInt(r2) - r1;
            if (block != null) {
                out.add(new Pocket(xo - xs, Y + yo, this.cz + zo - zs, xs, zs, block, rnd.nextLong()));
            }
        }
        return out;
    }

    /** The original's material per aspect (its infused ores are our six Infused Stones; unknown vanilla blocks are named in the notes). */
    private String pocketBlock(String term, Random rnd) {
        switch (term) {
            case Terms.EARTH:
                return infused(3);
            case Terms.AIR:
                return infused(0);
            case Terms.WATER:
                return infused(2);
            case Terms.FIRE:
                return rnd.nextBoolean() ? infused(1) : "minecraft:lava";
            case Terms.ORDER:
                return infused(4);
            case Terms.ENTROPY:
                return infused(5);
            case Terms.METAL:
                if (rnd.nextFloat() <= 0.5) {
                    return "minecraft:iron_ore";
                }
                return rnd.nextFloat() <= 0.8 ? "minecraft:gold_ore" : "thaumaturge:ore_cinnabar";
            case Terms.MAGIC:
            case Terms.AURA:
                return infused(rnd.nextInt(6));
            case Terms.CRYSTAL:
                return "minecraft:amethyst_block";
            case Terms.SOUL:
                return "minecraft:soul_sand";
            case Terms.ENERGY:
                return "minecraft:redstone_block";
            case Terms.TREE:
                return rnd.nextBoolean() ? "minecraft:oak_log" : "thaumaturge:ore_amber";
            case Terms.FLESH:
            case Terms.HUNGER:
                return "thaumaturge:flesh_block";
            case Terms.SENSES:
                return "minecraft:lapis_ore";
            case Terms.MINE:
            case Terms.TOOL: {
                float f = rnd.nextFloat();
                if (f < 0.4F) {
                    return "minecraft:iron_ore";
                } else if (f < 0.5F) {
                    return "minecraft:gold_ore";
                } else if (f < 0.6F) {
                    return "minecraft:diamond_ore";
                } else if (f < 0.7F) {
                    return "minecraft:emerald_ore";
                } else if (f < 0.8F) {
                    return "minecraft:lapis_ore";
                }
                int m = rnd.nextInt(8);
                return m == 0 ? "thaumaturge:ore_cinnabar" : m == 7 ? "thaumaturge:ore_amber" : infused(m - 1);
            }
            case Terms.GREED: {
                float f = rnd.nextFloat();
                return f < 0.4F ? "minecraft:gold_ore" : f < 0.6F ? "minecraft:diamond_ore" : f < 0.8F ? "minecraft:emerald_ore" : "minecraft:lapis_ore";
            }
            case Terms.TAINT:
                return "thaumaturge:taint_soil";
            case Terms.POISON:
                return "minecraft:slime_block";
            case Terms.EXCHANGE:
                return "thaumaturge:ore_cinnabar";
            case Terms.MIND:
                return rnd.nextBoolean() ? "minecraft:bookshelf" : "thaumichorizons:brain";
            case Terms.MAN: {
                int m = rnd.nextInt(3);
                return m == 0 ? "minecraft:bookshelf" : m == 1 ? "thaumichorizons:brain" : "thaumaturge:flesh_block";
            }
            case Terms.CRAFT:
                return "minecraft:crafting_table";
            default:
                return "minecraft:stone";
        }
    }

    // ================================================================ columns
    /** The layer stack at an absolute (x, z), or null outside the circle of the plane. */
    @Nullable
    public Column column(int x, int z) {
        int rz = z - this.cz;
        long r2 = (long) x * x + (long) rz * rz;
        if (r2 > (long) this.radius * this.radius) {
            return null;
        }
        int h = (int) Math.sqrt((double) ((long) this.radius * this.radius - r2));
        int lower = Y - h;
        int cap = Y + h;
        int[] tops = new int[this.layers.size()];
        int surface = Integer.MIN_VALUE;
        for (int i = 0; i < tops.length; i++) {
            PlaneMath.Layer layer = this.layers.get(i);
            int top = layer.level();
            if (layer.noisy() && this.noise != 0) {
                top += this.noiseTop(i, x, rz);
            }
            tops[i] = Math.min(top, cap);
            surface = Math.max(surface, tops[i]);
        }
        int owner = 0;
        for (int i = 0; i < tops.length; i++) {
            if (tops[i] >= surface) {
                owner = i;
            }
        }
        return new Column(lower, tops, surface, owner);
    }

    /**
     * The height offset of a noisy layer: vanilla Perlin octaves (ten, as the original's {@code NoiseGeneratorOctaves(rand, 10)}) seeded from the plane
     * seed and the layer, sampled at {@code (x, z) * n / 50} (the original scaled by n/25), height {@code noise * n / 100 * 12}.
     */
    private int noiseTop(int layer, int x, int rz) {
        double f = this.noise / 50.0;
        return (int) (this.heightNoise[layer].getValue(x * f, 0.0, rz * f) * this.noise / 100.0 * 12.0);
    }

    /** The layer index whose block fills height y of a column: the last layer reaching it. */
    private static int layerAt(Column c, int y) {
        for (int i = c.tops.length - 1; i >= 0; i--) {
            if (c.tops[i] >= y) {
                return i;
            }
        }
        return -1;
    }

    // ================================================================ painting
    /** True when the chunk can hold any of this plane (within the sphere's square). */
    public boolean touches(ChunkPos pos) {
        int minX = pos.getMinBlockX();
        int minZ = pos.getMinBlockZ();
        return minX <= this.radius && minX + 15 >= -this.radius && minZ <= this.cz + this.radius && minZ + 15 >= this.cz - this.radius;
    }

    /**
     * True when the chunk's square comes within the plane's radius of its axis (x 0, z {@link #cz}): the horizontal distance from the nearest block of
     * the chunk to the axis is at most the radius. Tighter than {@link #touches}: the corner chunks of the square paint nothing.
     */
    public boolean reaches(ChunkPos pos) {
        int minX = pos.getMinBlockX();
        int minZ = pos.getMinBlockZ();
        long dx = Math.max(0, Math.max(minX, -(minX + 15)));
        long dz = Math.max(0, Math.max(minZ - this.cz, this.cz - (minZ + 15)));
        return dx * dx + dz * dz <= (long) this.radius * this.radius;
    }

    /** Draws this plane's part of the chunk (a ProtoChunk during generation, any ChunkAccess in tests). */
    public void paint(ChunkAccess chunk) {
        ChunkPos cp = chunk.getPos();
        if (!this.touches(cp)) {
            return;
        }
        int minX = cp.getMinBlockX();
        int minZ = cp.getMinBlockZ();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        this.paintLayers(chunk, mp, minX, minZ);
        this.paintCaves(chunk, mp, minX, minZ);
        this.paintPockets(chunk, mp, minX, minZ);
        this.paintLater(chunk, mp, minX, minZ);
        if (this.fleshLayer() >= 0) {
            this.paintClumps(chunk, mp, minX, minZ, this.fleshLayer());
            this.paintMid(chunk, mp, minX, minZ);
        }
        this.paintMounds(chunk, mp, minX, minZ);
        this.paintClearing(chunk, mp, minX, minZ);
        this.paintRingsAndShell(chunk, mp, minX, minZ);
        this.paintPad(chunk, mp, minX, minZ);
    }

    /**
     * H7-3: ravines, (clouds: H7-3b hook inside {@link PlaneFeatures#paint}), surface and underground features, fossils (drawn after the pockets and before the
     * rings, as the original calls its stubs).
     */
    private void paintLater(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        this.features().paint(chunk);
    }

    /** The finished passes of this plan (derived on first use, never saved). */
    public PlaneFeatures features() {
        PlaneFeatures f = this.features;
        if (f == null) {
            synchronized (this) {
                f = this.features;
                if (f == null) {
                    f = new PlaneFeatures(this);
                    this.features = f;
                }
            }
        }
        return f;
    }

    private static void put(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int x, int y, int z, BlockState state) {
        if (y < 1 || y > 254) {
            return;
        }
        chunk.setBlockState(mp.set(x, y, z), state, false);
    }

    private int fleshLayer() {
        for (int i = 0; i < this.layers.size(); i++) {
            if (this.layers.get(i).block().equals(FLESH_BLOCK)) {
                return i;
            }
        }
        return -1;
    }

    private void paintLayers(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        BlockState[] states = new BlockState[this.layers.size()];
        for (int i = 0; i < states.length; i++) {
            states[i] = PlaneBlocks.state(this.layers.get(i).block());
        }
        int fl = this.fleshLayer();
        BlockState mycelium = Blocks.MYCELIUM.defaultBlockState();
        BlockState dirt = Blocks.DIRT.defaultBlockState();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = minX + lx;
                int z = minZ + lz;
                Column c = this.column(x, z);
                if (c == null) {
                    continue;
                }
                boolean halo = fl >= 0 && this.inHalo(x, z);
                for (int y = Math.max(1, c.lower); y <= c.surface; y++) {
                    int i = layerAt(c, y);
                    if (i < 0) {
                        continue;
                    }
                    // the Flesh layer is mycelium over dirt, except in the halo of a mound where it stays flesh
                    put(chunk, mp, x, y, z, i == fl && !halo ? (y == c.tops[i] ? mycelium : dirt) : states[i]);
                }
                this.dressSurface(chunk, mp, x, z, c, halo);
            }
        }
    }

    /** The mycelium surface: a column whose top is the Flesh layer, outside every halo. */
    private boolean isMycelium(int x, int z, Column c, int fl) {
        return c != null && c.surfaceLayer == fl && !this.inHalo(x, z);
    }

    /** True within the crater, its rim and its mound (and one block more). */
    private boolean inCraterReach(int x, int z) {
        double r = Math.sqrt((double) x * x + (double) (z - this.cz) * (z - this.cz));
        return r <= CRATER_RADIUS * (1.0 + RAGGED) + MOUND_OUT + 1.0;
    }

    // ---------------------------------------------------------------- flesh mounds
    private double mountLump(Mound m, double angle) {
        double p1 = (m.sub() & 1023L) / 1023.0 * (Math.PI * 2);
        double p2 = ((m.sub() >> 10) & 1023L) / 1023.0 * (Math.PI * 2);
        double p3 = ((m.sub() >> 20) & 1023L) / 1023.0 * (Math.PI * 2);
        return m.r() * (1.0 + 0.2 * (0.5 * Math.sin(3.0 * angle + p1) + 0.3 * Math.sin(5.0 * angle + p2) + 0.2 * Math.sin(2.0 * angle + p3)));
    }

    /** The top block of a mound's dome in a column, or {@code Integer.MIN_VALUE} outside its lumpy footprint. */
    public int domeTop(Mound m, int x, int z) {
        int dx = x - m.cx();
        int dz = z - m.cz();
        double d = Math.sqrt(dx * dx + dz * dz);
        double rad = this.mountLump(m, Math.atan2(dz, dx));
        if (d >= rad) {
            return Integer.MIN_VALUE;
        }
        double lumps = 0.85 + 0.3 * noise2(m.sub(), x * 0.5, z * 0.5, 3);
        return m.baseY() + Math.max(0, (int) Math.round(m.h() * Math.sqrt(1.0 - (d / rad) * (d / rad)) * lumps));
    }

    /** True for a cell of a mound's brain core: inside the core radius and with all six neighbours inside the dome, so no brain face is ever exposed. */
    public boolean isBrain(Mound m, int x, int y, int z) {
        if (y < m.baseY() + 1) {
            return false;
        }
        int dx = x - m.cx();
        int dz = z - m.cz();
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d > 0.6 * this.mountLump(m, Math.atan2(dz, dx)) || this.domeTop(m, x, z) < y + 1) {
            return false;
        }
        return this.domeTop(m, x + 1, z) >= y && this.domeTop(m, x - 1, z) >= y && this.domeTop(m, x, z + 1) >= y && this.domeTop(m, x, z - 1) >= y;
    }

    /** True in the ragged halo (mound radius + 3) of any mound: the Flesh layer stays flesh there. */
    public boolean inHalo(int x, int z) {
        for (Mound m : this.mounds) {
            int dx = x - m.cx();
            int dz = z - m.cz();
            double lim = m.r() + 3 + 1.8 * (noise2(m.sub(), x * 0.3, z * 0.3, 5) * 2.0 - 1.0);
            if (dx * dx + dz * dz <= lim * lim) {
                return true;
            }
        }
        return false;
    }

    /**
     * Mound descriptors: one per about {@code 600 * 0.25 / flesh fraction} columns of Flesh-layer surface (a plane with Flesh 0.25 gets one per 600), radius 3-6,
     * height 2-5, on Flesh-layer columns outside the crater and its mound, not overlapping each other. Chosen with a seeded Random: deterministic.
     */
    private List<Mound> planMounds() {
        int fl = this.fleshLayer();
        if (fl < 0) {
            return new ArrayList<>();
        }
        int fleshColumns = 0;
        for (int x = -this.radius; x <= this.radius; x++) {
            for (int z = this.cz - this.radius; z <= this.cz + this.radius; z++) {
                Column c = this.column(x, z);
                if (c != null && c.surfaceLayer == fl) {
                    fleshColumns++;
                }
            }
        }
        double perMound = 600.0 * 0.25 / Math.max(0.02, this.profile.f(Terms.FLESH));
        int want = Math.min(80, (int) Math.round(fleshColumns / Math.max(150.0, Math.min(3000.0, perMound))));
        this.midWant = want;
        return this.scatter(fl, want, 3, 4, 2, 4, 0xF1E5AL, List.of(), 3.0);
    }

    private int midWant;

    /** The middle stage: as many as there are full mounds, smaller (radius 2-3, height 2-3), kept clear of the mounds and their halos. */
    private List<Mound> planMid() {
        int fl = this.fleshLayer();
        return fl < 0 ? new ArrayList<>() : this.scatter(fl, this.midWant, 2, 2, 2, 2, 0x3D1DL, this.mounds, 0.0);
    }

    /**
     * Seeded rejection sampling of mound descriptors on Flesh-layer columns: radius {@code rMin..rMin+rSpan}, height {@code hMin..hMin+hSpan}, outside the crater and its
     * mound, not overlapping each other, and at least {@code o.r + haloPad + 4} (lumpy) from every mound of {@code avoid}.
     */
    private List<Mound> scatter(int fl, int want, int rMin, int rSpan, int hMin, int hSpan, long salt, List<Mound> avoid, double haloPad) {
        List<Mound> out = new ArrayList<>();
        Random rnd = new Random(this.seed ^ salt);
        double craterReach = CRATER_RADIUS * (1.0 + RAGGED) + MOUND_OUT + 1.0;
        for (int attempt = 0; attempt < want * 40 && out.size() < want; attempt++) {
            int x = rnd.nextInt(2 * this.radius + 1) - this.radius;
            int z = this.cz + rnd.nextInt(2 * this.radius + 1) - this.radius;
            int r = rMin + rnd.nextInt(rSpan);
            int h = hMin + rnd.nextInt(hSpan);
            long sub = rnd.nextLong();
            double dc = Math.sqrt((double) x * x + (double) (z - this.cz) * (z - this.cz));
            int ext = (int) Math.ceil(r * 1.2) + 1;
            if (dc > this.radius - 10 - r || dc < craterReach + r * 1.2 + 4) {
                continue;
            }
            boolean overlaps = false;
            for (List<Mound> others : List.of(out, avoid)) {
                for (Mound o : others) {
                    double dd = Math.sqrt((double) (x - o.cx()) * (x - o.cx()) + (double) (z - o.cz()) * (z - o.cz()));
                    double need = others == avoid ? r * 1.2 + o.r() + haloPad + 5 : (r + o.r()) * 1.2 + 6;
                    if (dd < need) {
                        overlaps = true;
                    }
                }
            }
            if (overlaps) {
                continue;
            }
            int base = Integer.MIN_VALUE;
            boolean ok = true;
            for (int dx = -ext; dx <= ext && ok; dx++) {
                for (int dz = -ext; dz <= ext; dz++) {
                    Column c = this.column(x + dx, z + dz);
                    if (c == null) {
                        ok = false;
                        break;
                    }
                    base = Math.max(base, c.surface);
                }
            }
            Column centre = this.column(x, z);
            if (ok && centre != null && centre.surfaceLayer == fl && base < 235) {
                out.add(new Mound(x, z, base, r, h, sub));
            }
        }
        return out;
    }

    /** True near a middle-stage clump (its footprint and three blocks): young clumps keep clear so that nothing flesh ever touches them. */
    private boolean nearMid(int x, int z) {
        for (Mound m : this.midMounds) {
            double lim = m.r() * 1.2 + 3.0;
            if ((double) (x - m.cx()) * (x - m.cx()) + (double) (z - m.cz()) * (z - m.cz()) <= lim * lim) {
                return true;
            }
        }
        return false;
    }

    private void paintMid(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        if (this.midMounds.isEmpty()) {
            return;
        }
        BlockState flesh = PlaneBlocks.state(FLESH_BLOCK);
        BlockState brain = PlaneBlocks.state("thaumichorizons:brain");
        for (Mound m : this.midMounds) {
            int ext = (int) Math.ceil(m.r() * 1.2) + 1;
            if (m.cx() + ext < minX || m.cx() - ext > minX + 15 || m.cz() + ext < minZ || m.cz() - ext > minZ + 15) {
                continue;
            }
            for (int x = Math.max(minX, m.cx() - ext); x <= Math.min(minX + 15, m.cx() + ext); x++) {
                for (int z = Math.max(minZ, m.cz() - ext); z <= Math.min(minZ + 15, m.cz() + ext); z++) {
                    int top = this.domeTop(m, x, z);
                    Column c = top == Integer.MIN_VALUE ? null : this.column(x, z);
                    if (c == null) {
                        continue;
                    }
                    for (int y = Math.min(c.surface + 1, m.baseY()); y <= top; y++) {
                        // flesh at the base and wherever a side faces open air; the brain's top stays bare
                        boolean wrapped = y <= m.baseY() || this.domeTop(m, x + 1, z) < y || this.domeTop(m, x - 1, z) < y || this.domeTop(m, x, z + 1) < y
                                || this.domeTop(m, x, z - 1) < y;
                        put(chunk, mp, x, y, z, wrapped ? flesh : brain);
                    }
                }
            }
        }
    }

    private void paintMounds(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        if (this.mounds.isEmpty()) {
            return;
        }
        BlockState flesh = PlaneBlocks.state(FLESH_BLOCK);
        BlockState brain = PlaneBlocks.state("thaumichorizons:brain");
        for (Mound m : this.mounds) {
            int ext = (int) Math.ceil(m.r() * 1.2) + 1;
            if (m.cx() + ext < minX || m.cx() - ext > minX + 15 || m.cz() + ext < minZ || m.cz() - ext > minZ + 15) {
                continue;
            }
            for (int x = Math.max(minX, m.cx() - ext); x <= Math.min(minX + 15, m.cx() + ext); x++) {
                for (int z = Math.max(minZ, m.cz() - ext); z <= Math.min(minZ + 15, m.cz() + ext); z++) {
                    int top = this.domeTop(m, x, z);
                    Column c = top == Integer.MIN_VALUE ? null : this.column(x, z);
                    if (c == null) {
                        continue;
                    }
                    for (int y = Math.min(c.surface + 1, m.baseY()); y <= top; y++) {
                        put(chunk, mp, x, y, z, this.isBrain(m, x, y, z) ? brain : flesh);
                    }
                }
            }
        }
    }

    private boolean chance(int x, int z, int salt, double p) {
        return this.u(x, 0, z, salt) < p;
    }

    /** The surface dressing of the layer on top (the original's {@code drawLayer} top-block branch), one column at a time so chunks never meet. */
    private void dressSurface(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int x, int z, Column c, boolean halo) {
        int sy = c.surface;
        if (sy < 1 || sy + 4 > 254) {
            return;
        }
        String top = this.layers.get(c.surfaceLayer).block();
        boolean opaque = true;
        switch (top) {
            case "minecraft:water":
                opaque = false;
                if (this.cold) {
                    put(chunk, mp, x, sy, z, Blocks.ICE.defaultBlockState());
                } else if (this.life > 0 && this.chance(x, z, S_LILY, 0.01)) {
                    put(chunk, mp, x, sy + 1, z, Blocks.LILY_PAD.defaultBlockState());
                }
                break;
            case "minecraft:dirt":
                this.dressDirt(chunk, mp, x, z, sy);
                break;
            case FLESH_BLOCK:
                // mycelium: no grass plants; mushrooms at a low rate (the halo stays bare flesh)
                if (!halo && this.chance(x, z, S_MUSH, 0.015)) {
                    put(chunk, mp, x, sy + 1, z, (this.u(x, 7, z, S_MUSH) < 0.5 ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM).defaultBlockState());
                }
                break;
            case "minecraft:sand":
                if (this.life > 10) {
                    if (this.life >= 20 && this.chance(x, z, S_SAND, 0.01)) {
                        put(chunk, mp, x, sy + 1, z, Blocks.DEAD_BUSH.defaultBlockState());
                    } else if (this.chance(x, z, S_SAND + 100, 0.02)) {
                        put(chunk, mp, x, sy + 1, z, Blocks.CACTUS.defaultBlockState());
                    }
                }
                break;
            default:
                break;
        }
        if (this.profile.has(Terms.ELDRITCH) && this.chance(x, z, S_PILLAR, 0.005)) {
            BlockState pillar = PlaneBlocks.state("thaumaturge:stone_eldritch_pillar");
            for (int k = 0; k < 4; k++) {
                put(chunk, mp, x, sy + k, z, pillar);
            }
        }
        if (this.profile.has(Terms.CRAFT) && this.chance(x, z, S_PEDESTAL, 0.005)) {
            put(chunk, mp, x, sy + 1, z, PlaneBlocks.state("thaumaturge:pedestal_arcane"));
        }
        if (this.profile.has(Terms.TAINT) && opaque && this.chance(x, z, S_FIBRE, 0.01)) {
            put(chunk, mp, x, sy + 1, z, PlaneBlocks.state("thaumaturge:taint_fibre"));
        }
        if (this.cold && opaque) {
            put(chunk, mp, x, sy + 1, z, PlaneBlocks.snow());
        }
    }

    private static final String[] FLOWERS = {"minecraft:dandelion", "minecraft:poppy", "minecraft:blue_orchid", "minecraft:allium", "minecraft:azure_bluet",
            "minecraft:red_tulip", "minecraft:orange_tulip", "minecraft:white_tulip", "minecraft:pink_tulip", "minecraft:oxeye_daisy", "minecraft:cornflower",
            "minecraft:lily_of_the_valley"};
    private static final String[] SAPLINGS = {"minecraft:oak_sapling", "minecraft:spruce_sapling", "minecraft:birch_sapling", "minecraft:jungle_sapling",
            "minecraft:acacia_sapling", "minecraft:dark_oak_sapling"};

    private void dressDirt(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int x, int z, int sy) {
        if (this.life <= 0) {
            return;
        }
        put(chunk, mp, x, sy, z, Blocks.GRASS_BLOCK.defaultBlockState());
        if (this.life < 10) {
            return;
        }
        if ((this.life >= 20 || this.profile.has(Terms.CROP) || this.profile.has(Terms.HARVEST)) && this.chance(x, z, S_CROP, 0.02)) {
            int k = (int) (this.u(x, 1, z, S_CROPKIND) * 10);
            switch (k) {
                case 0:
                case 1:
                case 2:
                    put(chunk, mp, x, sy, z, Blocks.FARMLAND.defaultBlockState());
                    put(chunk, mp, x, sy + 1, z, (k == 0 ? Blocks.CARROTS : k == 1 ? Blocks.POTATOES : Blocks.WHEAT).defaultBlockState());
                    break;
                case 3:
                    put(chunk, mp, x, sy + 1, z, Blocks.MELON.defaultBlockState());
                    break;
                case 4:
                    put(chunk, mp, x, sy + 1, z, Blocks.PUMPKIN.defaultBlockState());
                    break;
                case 6:
                case 7:
                    put(chunk, mp, x, sy, z, Blocks.MYCELIUM.defaultBlockState());
                    put(chunk, mp, x, sy + 1, z, (k == 6 ? Blocks.RED_MUSHROOM : Blocks.BROWN_MUSHROOM).defaultBlockState());
                    break;
                case 8:
                    put(chunk, mp, x, sy + 1, z, Blocks.FERN.defaultBlockState());
                    break;
                case 9:
                    put(chunk, mp, x, sy + 1, z, Blocks.AZURE_BLUET.defaultBlockState());
                    break;
                default:
                    break;
            }
        } else if ((this.life >= 15 || this.profile.has(Terms.TREE)) && this.chance(x, z, S_TREE, 0.02)) {
            int k = (int) (this.u(x, 1, z, S_TREEKIND) * 10);
            if (k < 6) {
                put(chunk, mp, x, sy + 1, z, PlaneBlocks.state(SAPLINGS[k]));
            } else if (k == 6 && (this.biome.equals("thaumaturge:magical_forest") || this.profile.amount(Terms.MAGIC) > 10 || this.profile.amount(Terms.AURA) > 5)
                    && this.u(x, 2, z, S_TREEKIND) < 0.25 && PlaneBlocks.exists("thaumaturge:silverwood_sapling")) {
                put(chunk, mp, x, sy + 1, z, PlaneBlocks.state("thaumaturge:silverwood_sapling"));
            } else if (k == 7 && this.u(x, 3, z, S_TREEKIND) < 0.34 && PlaneBlocks.exists("thaumaturge:greatwood_sapling")) {
                put(chunk, mp, x, sy + 1, z, PlaneBlocks.state("thaumaturge:greatwood_sapling"));
            }
        } else if ((this.life >= 10 || this.profile.has(Terms.PLANT)) && this.chance(x, z, S_FLOWER, 0.05)) {
            int k = (int) (this.u(x, 1, z, S_FLOWERKIND) * 18);
            put(chunk, mp, x, sy + 1, z, k < FLOWERS.length ? PlaneBlocks.state(FLOWERS[k]) : (k == 16 ? Blocks.SHORT_GRASS : Blocks.FERN).defaultBlockState());
        }
    }

    /**
     * The first stage of growth: small bare brain clumps on the mycelium (the original's 1 in 300 per column; 3x2x2 or 2x3x2, and some small 2x1x1 or 1x1x2 ones so they
     * read as young), outside every halo, the crater and the middle-stage clumps. No flesh touches them. Drawn after the caves and pockets from the anchors near this
     * chunk so a clump may cross a chunk border; a column whose mycelium was carved away gets no brain.
     */
    private void paintClumps(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ, int fl) {
        BlockState brain = PlaneBlocks.state("thaumichorizons:brain");
        for (int ax = minX - 3; ax < minX + 16; ax++) {
            for (int az = minZ - 3; az < minZ + 16; az++) {
                if (!this.chance(ax, az, S_BRAIN, 1.0 / 300.0)) {
                    continue;
                }
                double kind = this.u(ax, 5, az, S_BRAINDIR);
                int xl = kind < 0.3 ? 3 : kind < 0.6 ? 2 : kind < 0.8 ? 2 : 1;
                int zl = kind < 0.3 ? 2 : kind < 0.6 ? 3 : 1;
                int hl = kind < 0.6 ? 2 : kind < 0.8 ? 1 : 2;
                for (int dx = 0; dx < xl; dx++) {
                    for (int dz = 0; dz < zl; dz++) {
                        int x = ax + dx;
                        int z = az + dz;
                        if (x < minX || x > minX + 15 || z < minZ || z > minZ + 15 || this.inCraterReach(x, z) || this.nearMid(x, z)) {
                            continue;
                        }
                        Column c = this.column(x, z);
                        if (!this.isMycelium(x, z, c, fl) || c.surface + hl + 1 > 254 || !chunk.getBlockState(mp.set(x, c.surface, z)).is(Blocks.MYCELIUM)) {
                            continue;
                        }
                        for (int dy = 1; dy <= hl; dy++) {
                            put(chunk, mp, x, c.surface + dy, z, brain);
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- caves
    /** The original's cave test: a noise blob inside the cave's box, compact toward its edges. */
    public boolean carves(Cave c, int x, int y, int z) {
        if (x < c.x0 || x >= c.x0 + c.xs || z < c.z0 || z >= c.z0 + c.zs || y < c.y0 || y >= c.y0 + 16) {
            return false;
        }
        double dx = (x - (c.x0 + c.xs / 2.0)) / (c.xs / 2.0);
        double dz = (z - (c.z0 + c.zs / 2.0)) / (c.zs / 2.0);
        double dy = (y - (c.y0 + 8.0)) / 8.0;
        double d = Math.sqrt(dx * dx + dz * dz + dy * dy);
        double f = 0.18 + this.noise / 100.0 * 0.12;
        double v = noise3(c.sub, x * f, y * f * 1.5, z * f);
        return v * 0.6 + (1.0 - d) * 0.5 > 0.45;
    }

    private static final String[] CAVE_DRESS = {Terms.EARTH, Terms.FIRE, Terms.ORDER, Terms.AIR, Terms.WATER, Terms.ENTROPY, Terms.METAL, Terms.DEATH,
            Terms.UNDEAD, Terms.SENSES, Terms.GREED};

    private void paintCaves(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        List<Cave> near = new ArrayList<>();
        for (Cave c : this.caves) {
            if (c.x0 <= minX + 15 && c.x0 + c.xs > minX && c.z0 <= minZ + 15 && c.z0 + c.zs > minZ) {
                near.add(c);
            }
        }
        if (near.isEmpty()) {
            return;
        }
        boolean[] carved = new boolean[16 * 16 * 256];
        BlockState air = Blocks.AIR.defaultBlockState();
        for (Cave c : near) {
            for (int x = Math.max(c.x0, minX); x < Math.min(c.x0 + c.xs, minX + 16); x++) {
                for (int z = Math.max(c.z0, minZ); z < Math.min(c.z0 + c.zs, minZ + 16); z++) {
                    for (int y = Math.max(c.y0, 1); y < Math.min(c.y0 + 16, 254); y++) {
                        if (!this.carves(c, x, y, z)) {
                            continue;
                        }
                        if (chunk.getBlockState(mp.set(x, y, z)).is(Blocks.WATER)) {
                            continue;
                        }
                        carved[((x - minX) * 16 + (z - minZ)) * 256 + y] = true;
                        chunk.setBlockState(mp, air, false);
                    }
                }
            }
        }
        double[] cum = new double[CAVE_DRESS.length];
        double running = 0.0;
        boolean any = false;
        for (int i = 0; i < CAVE_DRESS.length; i++) {
            if (this.profile.has(CAVE_DRESS[i])) {
                running += this.profile.f(CAVE_DRESS[i]);
                any = true;
            }
            cum[i] = running;
        }
        if (!any) {
            return;
        }
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                for (int y = 2; y < 254; y++) {
                    if (!carved[(lx * 16 + lz) * 256 + y] || carved[(lx * 16 + lz) * 256 + y - 1]) {
                        continue;
                    }
                    int x = minX + lx;
                    int z = minZ + lz;
                    if (!(this.u(x, y, z, S_CAVEDRESS) < 1.0 / 50.0) || chunk.getBlockState(mp.set(x, y - 1, z)).isAir()) {
                        continue;
                    }
                    double which = this.u(x, y, z, S_CAVEPICK);
                    for (int i = 0; i < CAVE_DRESS.length; i++) {
                        if (this.profile.has(CAVE_DRESS[i])) {
                            double f = this.profile.f(CAVE_DRESS[i]);
                            if (which <= f) {
                                chunk.setBlockState(mp.set(x, y, z), this.caveDressing(CAVE_DRESS[i], this.u(x, y, z, S_CAVEGREED) < 0.5), false);
                                break;
                            }
                            which -= f;
                        }
                    }
                }
            }
        }
    }

    private BlockState caveDressing(String term, boolean coin) {
        switch (term) {
            case Terms.EARTH:
                return PlaneBlocks.state("thaumaturge:crystal_terra");
            case Terms.AIR:
                return PlaneBlocks.state("thaumaturge:crystal_aer");
            case Terms.WATER:
                return PlaneBlocks.state("thaumaturge:crystal_aqua");
            case Terms.FIRE:
                return PlaneBlocks.state("thaumaturge:crystal_ignis");
            case Terms.ORDER:
                return PlaneBlocks.state("thaumaturge:crystal_ordo");
            case Terms.ENTROPY:
                return PlaneBlocks.state("thaumaturge:crystal_perditio");
            case Terms.DEATH:
            case Terms.UNDEAD:
                return PlaneBlocks.state("minecraft:soul_sand");
            case Terms.SENSES:
                return PlaneBlocks.state("minecraft:lapis_block");
            case Terms.GREED:
                return PlaneBlocks.state(coin ? "minecraft:gold_block" : "minecraft:emerald_block");
            default:
                return PlaneBlocks.state(coin ? "minecraft:gold_block" : "minecraft:iron_block");
        }
    }

    // ---------------------------------------------------------------- pockets
    private void paintPockets(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        for (Pocket p : this.pockets) {
            if (p.x0 > minX + 15 || p.x0 + p.xs <= minX || p.z0 > minZ + 15 || p.z0 + p.zs <= minZ) {
                continue;
            }
            BlockState state = PlaneBlocks.state(p.block);
            for (int x = Math.max(p.x0, minX); x < Math.min(p.x0 + p.xs, minX + 16); x++) {
                for (int z = Math.max(p.z0, minZ); z < Math.min(p.z0 + p.zs, minZ + 16); z++) {
                    int top = 1 + (hash(p.sub, x, 0, z, 1) < 0.5 ? 0 : 1);
                    int bottom = -1 - (hash(p.sub, x, 0, z, 2) < 0.5 ? 0 : 1);
                    for (int dy = bottom; dy < top; dy++) {
                        int y = p.y + dy;
                        if (y < 1 || y > 254) {
                            continue;
                        }
                        BlockState existing = chunk.getBlockState(mp.set(x, y, z));
                        if (!existing.isAir() && !existing.is(Blocks.WATER)) {
                            chunk.setBlockState(mp, state, false);
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- rings, shell, pad
    private void paintRingsAndShell(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        int n = this.rings.size();
        BlockState boundary = PlaneBlocks.state("thaumichorizons:planar_boundary");
        BlockState[] ringStates = new BlockState[n];
        for (int i = 0; i < n; i++) {
            ringStates[i] = PlaneBlocks.state(this.rings.get(i));
        }
        double hi = (this.radius + 0.5) * (this.radius + 0.5);
        double lo = (this.radius - n - 0.5) * (this.radius - n - 0.5);
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = minX + lx;
                int rz = minZ + lz - this.cz;
                double flat = (double) x * x + (double) rz * rz;
                if (flat > hi) {
                    continue;
                }
                int dyMax = (int) Math.ceil(Math.sqrt(hi - flat)) + 1;
                int dyMin = flat < lo ? (int) Math.floor(Math.sqrt(lo - flat)) - 1 : 0;
                for (int dy = -dyMax; dy <= dyMax; dy++) {
                    if (Math.abs(dy) < dyMin) {
                        continue;
                    }
                    int y = Y + dy;
                    if (y < 0 || y > 255) {
                        continue;
                    }
                    int rd = (int) Math.round(Math.sqrt(flat + (double) dy * dy));
                    if (rd == this.radius) {
                        chunk.setBlockState(mp.set(x, y, minZ + lz), boundary, false);
                    } else if (rd < this.radius && this.radius - rd <= n) {
                        chunk.setBlockState(mp.set(x, y, minZ + lz), ringStates[this.radius - rd - 1], false);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- arrival crater
    // Geometry copied 1:1 from Concilium's VesselCrater (rimAt, cut, bowl, mound, CLEAR and the hash scheme), as pure functions of the plane seed.
    // Reference level REF = the plane's own terrain surface at the centre + 1 (the Vessel's hex level). Nothing is queued or broken at runtime: the
    // chunk simply never contains what the crater removes.
    /** Blocks deep at the centre. */
    public static final double DEPTH = 4.0;
    /** How far above the reference level the blast clears. */
    public static final int CLEAR = 10;
    /** The rim swells out by up to this share of the radius, never in: the crater is at least its radius everywhere. */
    public static final double RAGGED = 0.12;
    /** Nominal radius: the Vessel's craterRadius is two blocks past the farthest shard landing, spokes 8 to 12 out, so about 14 (its own config text says "about 14 blocks"). */
    public static final double CRATER_RADIUS = 14.0;
    private static final double MOUND_IN = 0.5;
    public static final double MOUND_OUT = 2.2;

    /** The rim's distance from the centre in a direction (radians): the radius, swollen by a seeded wobble. */
    public double rimAt(double angle) {
        double p1 = (this.seed & 1023L) / 1023.0 * (Math.PI * 2);
        double p2 = ((this.seed >> 10) & 1023L) / 1023.0 * (Math.PI * 2);
        double p3 = ((this.seed >> 20) & 1023L) / 1023.0 * (Math.PI * 2);
        double n = 0.5 * Math.sin(3.0 * angle + p1) + 0.3 * Math.sin(5.0 * angle + p2) + 0.2 * Math.sin(9.0 * angle + p3);
        return CRATER_RADIUS * (1.0 + RAGGED * (0.5 + 0.5 * n));
    }

    private double craterHash(int dx, int dz, int salt) {
        long v = dx * 73856093L ^ dz * 19349663L ^ salt * 83492791L ^ this.seed;
        v = (v ^ (v >>> 13)) * 1274126177L;
        return ((v ^ (v >>> 16)) & 0xFFFFL) / 65535.0;
    }

    /** How many layers the bowl cuts below the reference level in a column (0 at and beyond the rim, {@link #DEPTH} at the centre). */
    public int cut(int dx, int dz) {
        double r = Math.sqrt(dx * dx + dz * dz);
        double rim = this.rimAt(Math.atan2(dz, dx));
        if (r >= rim) {
            return 0;
        }
        double depth = DEPTH * (1.0 - (r / rim) * (r / rim));
        return (int) Math.round(Math.max(0.0, Math.min(DEPTH, depth + (r < 1.5 ? 0.0 : (this.craterHash(dx, dz, 1) - 0.5) * 0.8))));
    }

    /** Whether a column lies inside the rim's bowl proper (the mound's inner edge is MOUND_IN inside the rim). */
    public boolean inBowl(int dx, int dz) {
        return Math.sqrt(dx * dx + dz * dz) < this.rimAt(Math.atan2(dz, dx)) - MOUND_IN;
    }

    /** How high the mound stands on a column (0, 1 or 2; from MOUND_IN inside the rim to MOUND_OUT outside it). */
    public int mound(int dx, int dz) {
        double off = Math.sqrt(dx * dx + dz * dz) - this.rimAt(Math.atan2(dz, dx));
        if (off < -MOUND_IN || off >= MOUND_OUT) {
            return 0;
        }
        double h = this.craterHash(dx, dz, 2);
        if (off >= 0.0 && off < 1.3) {
            return h < 0.6 ? 2 : 1;
        }
        return h < 0.75 ? 1 : 0;
    }

    /** The top block of the bowl floor in a column inside the rim ({@code ref - cut}). */
    public int floorTop(int dx, int dz) {
        return this.ref - this.cut(dx, dz);
    }

    /** The block that makes the ground of a column's top: grass on dirt in a living plane, else the surface layer's own block (null where the surface is water). */
    private BlockState groundBlock(Column c, int x, int z) {
        String layer = this.layers.get(c.surfaceLayer).block();
        if (layer.equals("minecraft:water")) {
            return null;
        }
        if (layer.equals(FLESH_BLOCK)) {
            return this.inHalo(x, z) ? PlaneBlocks.state(FLESH_BLOCK) : Blocks.MYCELIUM.defaultBlockState();
        }
        return layer.equals("minecraft:dirt") && this.life > 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : PlaneBlocks.state(layer);
    }

    /** Draws the crater: inside the rim everything above ref - cut up to ref + CLEAR goes and the floor takes the surface block; the mound is raised from the ground left standing. */
    private void paintClearing(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        BlockState air = Blocks.AIR.defaultBlockState();
        int reach = (int) Math.ceil(CRATER_RADIUS * (1.0 + RAGGED) + MOUND_OUT) + 1;
        int top = Math.min(254, this.ref + CLEAR);
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                int x = dx;
                int z = this.cz + dz;
                if (x < minX || x > minX + 15 || z < minZ || z > minZ + 15) {
                    continue;
                }
                Column c = this.column(x, z);
                if (c == null) {
                    continue;
                }
                double r = Math.sqrt(dx * dx + dz * dz);
                boolean inside = r < this.rimAt(Math.atan2(dz, dx));
                int ground = c.surface; // the top solid block left standing
                BlockState block = this.groundBlock(c, x, z);
                if (inside) {
                    int floor = this.floorTop(dx, dz);
                    for (int y = floor + 1; y <= top; y++) {
                        chunk.setBlockState(mp.set(x, y, z), air, false);
                    }
                    if (c.surface > floor) {
                        ground = floor;
                        if (block != null) {
                            chunk.setBlockState(mp.set(x, floor, z), block, false);
                        }
                    }
                }
                int h = this.mound(dx, dz);
                if (h > 0 && block != null && Math.abs(ground + 1 - (this.ref + 1)) <= 3) {
                    for (int k = 1; k <= h; k++) {
                        chunk.setBlockState(mp.set(x, ground + k, z), block, false);
                    }
                }
            }
        }
    }

    /** Where the exit vortex stands: one above the pad's top. */
    public BlockPos exitPos() {
        return new BlockPos(0, this.padY + 1, this.cz);
    }

    /**
     * The arrival pad: 5 x 5 of arcane stone replacing the bowl floor's top blocks at the centre (flush with the floor round it, the Vessel's own living-stone floor),
     * two blocks of air above, the exit vortex in the middle one above the pad (permanent). The original put the pad at a fixed y 128.
     */
    private void paintPad(ChunkAccess chunk, BlockPos.MutableBlockPos mp, int minX, int minZ) {
        BlockState floor = PlaneBlocks.state("thaumaturge:stone_arcane");
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int x = dx;
                int z = this.cz + dz;
                if (x < minX || x > minX + 15 || z < minZ || z > minZ + 15) {
                    continue;
                }
                chunk.setBlockState(mp.set(x, this.padY, z), floor, false);
                chunk.setBlockState(mp.set(x, this.padY + 1, z), air, false);
                chunk.setBlockState(mp.set(x, this.padY + 2, z), air, false);
            }
        }
        BlockPos exit = this.exitPos();
        if (exit.getX() >= minX && exit.getX() <= minX + 15 && exit.getZ() >= minZ && exit.getZ() <= minZ + 15) {
            BlockState vortex = PlaneBlocks.state("thaumichorizons:planar_vortex_creative");
            chunk.setBlockState(exit, vortex, false);
            if (vortex.getBlock() instanceof net.minecraft.world.level.block.EntityBlock eb) {
                net.minecraft.world.level.block.entity.BlockEntity be = eb.newBlockEntity(exit, vortex);
                if (be != null) {
                    chunk.setBlockEntity(be);
                }
            }
        }
    }

    // ================================================================ creature points
    /** The creature candidates of the plan: the first {@link PlaneMath#MAX_CREATURES} that the original's per-column rolls produce, columns taken in a scattered order. */
    public List<Spawn> spawns() {
        List<Spawn> s = this.spawns;
        if (s == null) {
            s = List.copyOf(this.planSpawns());
            this.spawns = s;
        }
        return s;
    }

    private static final String[] CRITTERS = {"cow", "pig", "chicken", "sheep", "horse", "ocelot", "wolf"};
    private static final int[] PRIMES = {7919, 7927, 7933, 7937, 7949, 7951};

    private List<Spawn> planSpawns() {
        List<Spawn> out = new ArrayList<>();
        int side = 2 * this.radius + 1;
        long n = (long) side * side;
        long step = 7919;
        for (int p : PRIMES) {
            if (n % p != 0) {
                step = p;
                break;
            }
        }
        boolean critters = this.life >= 50 || this.profile.has(Terms.BEAST);
        boolean mercurial = this.profile.has(Terms.POISON) || this.profile.has(Terms.EXCHANGE) || this.profile.has(Terms.METAL) || this.profile.has(Terms.MECHANISM);
        boolean meat = this.profile.has(Terms.SLIME) || this.profile.has(Terms.FLESH) || this.profile.has(Terms.HUNGER);
        boolean slime = this.profile.has(Terms.SLIME);
        boolean taint = this.profile.has(Terms.TAINT);
        boolean squids = this.life > 40 || this.profile.has(Terms.BEAST);
        for (long k = 0; k < n && out.size() < PlaneMath.MAX_CREATURES; k++) {
            long idx = (k * step) % n;
            int x = (int) (idx / side) - this.radius;
            int z = (int) (idx % side) - this.radius + this.cz;
            Column c = this.column(x, z);
            if (c == null || c.surface < 2) {
                continue;
            }
            String top = this.layers.get(c.surfaceLayer).block();
            boolean water = top.equals("minecraft:water");
            if (water && this.cold) {
                continue;
            }
            int y = c.surface + 1;
            if (water) {
                if (squids && this.chance(x, z, S_CRIT, 0.01)) {
                    out.add(new Spawn("squid", x, c.surface, z));
                }
                if (out.size() >= PlaneMath.MAX_CREATURES) {
                    break;
                }
            }
            if (critters && this.chance(x, z, S_CRIT + 1, 0.01)) {
                out.add(new Spawn(CRITTERS[(int) (this.u(x, 9, z, S_CRIT + 1) * CRITTERS.length)], x, y, z));
            }
            if (mercurial && out.size() < PlaneMath.MAX_CREATURES && this.chance(x, z, S_CRIT + 2, 0.01)) {
                out.add(new Spawn("mercurial_slime", x, y, z));
            }
            if (meat && out.size() < PlaneMath.MAX_CREATURES && this.chance(x, z, S_CRIT + 3, 0.01)) {
                out.add(new Spawn("meat_slime", x, y, z));
            }
            if (slime && out.size() < PlaneMath.MAX_CREATURES && this.chance(x, z, S_CRIT + 4, 0.01)) {
                out.add(new Spawn("slime", x, y, z));
            }
            if (taint && out.size() < PlaneMath.MAX_CREATURES && this.chance(x, z, S_CRIT + 5, 0.005)) {
                out.add(new Spawn("taintacle", x, y, z));
            }
            if (taint && out.size() < PlaneMath.MAX_CREATURES && this.chance(x, z, S_CRIT + 6, 0.005)) {
                out.add(new Spawn("taint_spore_swarmer", x, y, z));
            }
        }
        return out;
    }
}
