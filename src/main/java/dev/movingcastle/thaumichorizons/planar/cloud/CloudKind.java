package dev.movingcastle.thaumichorizons.planar.cloud;

import dev.movingcastle.thaumichorizons.planar.plane.PlaneProfile;
import dev.movingcastle.thaumichorizons.planar.plane.Terms;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;

/**
 * The ten planar cloud kinds (original {@code BlockCloud} metadata 0-9, facts 3.6): block name, glow, drop timer, rain tint and the generation weight
 * (stub-generation doc section 2). Pure: no registry access, so tests and the generator-side code can use it.
 */
public enum CloudKind {
    MUNDANE("cloud", "cloud", false, -1, 0x2040FF),
    PLASMA("plasma_cloud", "firecloud", true, -1, 0xFFFFFF),
    THUNDER("thundercloud", "thundercloud", false, 120, 0x2040FF),
    ACID("acid_cloud", "acidcloud", false, -1, 0x20FF40),
    ALLOY("alloy_cloud", "alloycloud", true, 480, 0x404040),
    TUMOROUS("tumorous_cloud", "fleshcloud", false, 480, 0xFF4020),
    VIS("vis_cloud", "viscloud", true, 80, 0xAA40C8),
    GLYPH("glyph_cloud", "glyphcloud", true, 360, 0xFFFFFF),
    SPORE("spore_cloud", "sporecloud", false, 280, 0xA0FFA0),
    ANIMUS("animus_cloud", "animuscloud", true, 550, 0xFFE640);

    /** The weight below which a kind does not take part in a plane. */
    public static final double MIN_WEIGHT = 0.05;

    private final String blockName;
    private final String texture;
    private final boolean glow;
    private final int dropTimer;
    private final int tint;

    CloudKind(String blockName, String texture, boolean glow, int dropTimer, int tint) {
        this.blockName = blockName;
        this.texture = texture;
        this.glow = glow;
        this.dropTimer = dropTimer;
        this.tint = tint;
    }

    /** The block (and item) name; also the feature key of the generator. */
    public String blockName() {
        return this.blockName;
    }

    /** The original's texture base name ({@code firecloud} for the Plasma Cloud); the top is this + {@code top}. */
    public String texture() {
        return this.texture;
    }

    /** Glowing kinds light 15 (the original's {@code cloudGlowingTH}). */
    public boolean glow() {
        return this.glow;
    }

    /** The original's drop timer in ticks, -1 for none (metadata order {@code -1,-1,120,-1,480,480,80,360,280,550}). */
    public int dropTimer() {
        return this.dropTimer;
    }

    /** The original's rain tint 0xRRGGBB (plasma and glyph white, the rest per {@code TileCloudRender}). */
    public int tint() {
        return this.tint;
    }

    public boolean setsOnFire() {
        return this == PLASMA || this == ALLOY;
    }

    /** The original's metadata index. */
    public int meta() {
        return this.ordinal();
    }

    @Nullable
    public static CloudKind byBlockName(String name) {
        for (CloudKind k : values()) {
            if (k.blockName.equals(name)) {
                return k;
            }
        }
        return null;
    }

    public static boolean isCloudKey(String key) {
        return byBlockName(key) != null;
    }

    /** The generation weight of this kind in a plane (stub-generation doc section 2, from each kind's research line). */
    public double weight(PlaneProfile p) {
        return switch (this) {
            case MUNDANE -> p.f(Terms.WEATHER) + 0.5 * p.f(Terms.WATER) + 0.5 * p.f(Terms.AIR);
            case THUNDER -> 0.5 * p.f(Terms.WEATHER) + p.f(Terms.ENERGY) + 0.25 * p.f(Terms.AIR);
            case PLASMA -> p.f(Terms.FIRE) + 0.5 * p.f(Terms.ENERGY) + 0.25 * p.f(Terms.LIGHT);
            case ACID -> p.f(Terms.POISON) + 0.5 * p.f(Terms.SLIME) + 0.5 * p.f(Terms.TAINT) + 0.25 * p.f(Terms.ENTROPY);
            case ALLOY -> p.f(Terms.METAL) + 0.5 * p.f(Terms.MECHANISM) + 0.5 * p.f(Terms.GREED) + 0.25 * p.f(Terms.TOOL);
            case TUMOROUS -> p.f(Terms.FLESH) + 0.5 * p.f(Terms.HUNGER) + 0.5 * p.f(Terms.BEAST) + 0.25 * p.f(Terms.MAN);
            case VIS -> p.f(Terms.AURA) + p.f(Terms.MAGIC) + 0.25 * p.f(Terms.CRYSTAL);
            case GLYPH -> p.f(Terms.MIND) + 0.5 * p.f(Terms.SENSES) + 0.25 * p.f(Terms.SOUL);
            case SPORE -> p.f(Terms.PLANT) + 0.5 * p.f(Terms.TREE) + 0.5 * p.f(Terms.CROP) + 0.5 * p.f(Terms.LIFE) + 0.25 * p.f(Terms.SLIME);
            case ANIMUS -> p.f(Terms.SOUL) + p.f(Terms.CRAFT) + 0.5 * p.f(Terms.MOTION) + 0.25 * p.f(Terms.LIFE);
        };
    }

    /** The kinds that take part in a plane (weight at least {@link #MIN_WEIGHT}), with their weights, in kind order. */
    public static Map<CloudKind, Double> cloudWeights(PlaneProfile p) {
        Map<CloudKind, Double> out = new LinkedHashMap<>();
        for (CloudKind k : values()) {
            double w = k.weight(p);
            if (w >= MIN_WEIGHT) {
                out.put(k, w);
            }
        }
        return out;
    }
}
