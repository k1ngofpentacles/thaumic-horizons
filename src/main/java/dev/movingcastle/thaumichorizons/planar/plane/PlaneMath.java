package dev.movingcastle.thaumichorizons.planar.plane;

import java.util.ArrayList;
import java.util.List;

/**
 * The pocket plane's numbers: pure functions of the {@link PlaneProfile} (original {@code PocketPlaneData}: radius, colour, noise, life, biome,
 * cave solidity, potion effects, the layer stack). Golden-vector tested.
 */
public final class PlaneMath {
    public static final int MIN_RADIUS = 32;
    public static final int MAX_RADIUS = 127;
    public static final int CENTRE_Y = 128;
    public static final int MAX_CREATURES = 100;

    private PlaneMath() {
    }

    /** {@code R = max(32, scale * S)} below 128, else 127. The original's scale was 0.75 on Thaumcraft 4 totals (see PlaneConfig for the host scale). */
    public static int radius(int total, double scale) {
        double r = total * scale;
        return r < 128.0 ? (int) Math.max(MIN_RADIUS, r) : MAX_RADIUS;
    }

    /** The original's {@code getColor}: each aspect's colour times its share of the total, channels truncated and summed. */
    public static int colour(List<int[]> colourAndAmount, int total) {
        int r = 0;
        int g = 0;
        int b = 0;
        for (int[] ca : colourAndAmount) {
            double frac = (double) ca[1] / total;
            r += (int) (((ca[0] >> 16) & 0xFF) * frac);
            g += (int) (((ca[0] >> 8) & 0xFF) * frac);
            b += (int) ((ca[0] & 0xFF) * frac);
        }
        return r * 256 * 256 + g * 256 + b;
    }

    /** Terrain noise 0-100: {@code 50 - 100 Order + 100 Entropy + 50 Motion + 100 Exchange + 50 Flight - 100 Travel} (int). */
    public static int noise(PlaneProfile p) {
        double n = 50.0;
        n -= p.f(Terms.ORDER) * 100.0;
        n += p.f(Terms.ENTROPY) * 100.0;
        n += p.f(Terms.MOTION) * 50.0;
        n += p.f(Terms.EXCHANGE) * 100.0;
        n += p.f(Terms.FLIGHT) * 50.0;
        n -= p.f(Terms.TRAVEL) * 100.0;
        return floor(n > 100.0 ? 100.0 : Math.max(n, 0.0));
    }

    /** Life 0-100 (the original's {@code calcLife}), int. */
    public static int life(PlaneProfile p) {
        double l = 0.0;
        l += p.f(Terms.LIGHT) * 25.0;
        l += p.f(Terms.WEATHER) * 25.0;
        l += p.f(Terms.LIFE) * 150.0;
        l -= p.f(Terms.POISON) * 75.0;
        l -= p.f(Terms.DEATH) * 100.0;
        l -= p.f(Terms.DARKNESS) * 25.0;
        l += p.f(Terms.SOUL) * 50.0;
        l += p.f(Terms.HEAL) * 150.0;
        l += p.f(Terms.AURA) * 50.0;
        l += p.f(Terms.SLIME) * 50.0;
        l += p.f(Terms.PLANT) * 100.0;
        l += p.f(Terms.TREE) * 100.0;
        l += p.f(Terms.BEAST) * 100.0;
        l += p.f(Terms.FLESH) * 50.0;
        l -= p.f(Terms.UNDEAD) * 50.0;
        l += p.f(Terms.MIND) * 25.0;
        l += p.f(Terms.SENSES) * 25.0;
        l += p.f(Terms.MAN) * 25.0;
        l += p.f(Terms.CROP) * 50.0;
        l += p.f(Terms.HARVEST) * 25.0;
        l -= p.f(Terms.WEAPON) * 25.0;
        l -= p.f(Terms.HUNGER) * 25.0;
        l += p.f(Terms.CLOTH) * 25.0;
        return floor(Math.max(0.0, Math.min(100.0, l)));
    }

    /** The original's {@code (int)} cast with its floor correction. */
    public static int floor(double v) {
        int i = (int) v;
        return (float) i > (float) v ? i - 1 : i;
    }

    /** Biome id: Taint, then Eldritch or Undead (eerie), else temperature and moisture unless Magic or Aura (magical forest). */
    public static String biome(PlaneProfile p) {
        if (p.has(Terms.TAINT)) {
            return "thaumaturge:tainted_lands";
        }
        if (p.has(Terms.ELDRITCH) || p.has(Terms.UNDEAD)) {
            return "thaumaturge:eerie";
        }
        if (p.amount(Terms.MAGIC) <= 0.0 && p.amount(Terms.AURA) <= 0.0) {
            double temp = 0.5;
            double moist = 0.5;
            temp += p.f(Terms.FIRE);
            temp -= p.f(Terms.WATER) * 0.5;
            temp -= p.f(Terms.ORDER) * 0.5;
            temp -= p.f(Terms.VOID) * 0.5;
            temp += p.f(Terms.LIGHT) * 0.5;
            temp -= p.f(Terms.WEATHER) * 0.25;
            temp += p.f(Terms.MOTION) * 0.5;
            temp -= p.f(Terms.COLD);
            temp += p.f(Terms.ENERGY) * 0.5;
            temp -= p.f(Terms.DARKNESS) * 0.25;
            temp = Math.max(0.0, Math.min(1.0, temp));
            moist += p.f(Terms.WATER);
            moist -= p.f(Terms.FIRE) * 0.5;
            moist -= p.f(Terms.ENTROPY) * 0.25;
            moist -= p.f(Terms.VOID) * 0.25;
            moist += p.f(Terms.WEATHER) * 0.5;
            moist += p.f(Terms.SLIME) * 0.5;
            moist = Math.max(0.0, Math.min(1.0, moist));
            if (temp > 0.8) {
                return "minecraft:desert";
            } else if (temp > 0.5) {
                return moist < 0.4 ? "minecraft:savanna" : "minecraft:jungle";
            } else if (temp > 0.2) {
                return moist < 0.4 ? "minecraft:plains" : "minecraft:taiga";
            }
            return "minecraft:snowy_plains";
        }
        return "thaumaturge:magical_forest";
    }

    /** Cold biomes get snow on opaque tops and ice instead of water. */
    public static boolean coldBiome(String biome) {
        return biome.equals("minecraft:snowy_plains") || biome.equals("minecraft:taiga");
    }

    /** Cave solidity 0-1 (float arithmetic as the original). */
    public static float solidity(PlaneProfile p) {
        float s = 0.5F;
        s = (float) (s - p.f(Terms.AIR) * 0.5);
        s = (float) (s + p.f(Terms.ORDER) * 0.25);
        s = (float) (s - p.f(Terms.VOID));
        s = (float) (s - p.f(Terms.FLIGHT) * 0.5);
        s = (float) (s + p.f(Terms.CRAFT) * 0.5);
        s = (float) (s - p.f(Terms.TRAP) * 0.5);
        return s <= 0.0F ? 0.0F : Math.min(s, 1.0F);
    }

    public static int caveCount(int radius, float solidity) {
        return (int) ((float) (radius * radius * radius / 10000) * (solidity + 0.1F));
    }

    public static int pocketCount(int radius) {
        return radius * radius * radius / 200;
    }

    /** The potion effect ids the original stored, in its order, duplicates included (Motion and Travel both give Speed). */
    public static List<String> effects(PlaneProfile p) {
        List<String> e = new ArrayList<>();
        if (p.has(Terms.MOTION)) {
            e.add("minecraft:speed");
        }
        if (p.has(Terms.FLIGHT)) {
            e.add("minecraft:jump_boost");
        }
        if (p.has(Terms.HEAL)) {
            e.add("minecraft:regeneration");
        }
        if (p.has(Terms.TRAVEL)) {
            e.add("minecraft:speed");
        }
        if (p.has(Terms.TOOL)) {
            e.add("minecraft:haste");
        }
        if (p.has(Terms.WEAPON)) {
            e.add("minecraft:strength");
        }
        if (p.has(Terms.ARMOR)) {
            e.add("minecraft:resistance");
        }
        return e;
    }

    /** The ring blocks inside the shell, outermost first: radius R-1, R-2, ... (original {@code drawRings}). */
    public static List<String> rings(PlaneProfile p) {
        List<String> r = new ArrayList<>();
        if (p.has(Terms.ELDRITCH)) {
            r.add("thaumaturge:stone_ancient");
        }
        if (p.has(Terms.DARKNESS)) {
            r.add("minecraft:obsidian");
        }
        if (p.has(Terms.ELDRITCH)) {
            r.add("thaumaturge:stone_ancient");
        }
        if (p.has(Terms.CRYSTAL)) {
            r.add("minecraft:glass");
        }
        if (p.has(Terms.COLD)) {
            r.add("minecraft:packed_ice");
        }
        return r;
    }

    /** One stratum of the layer stack (a bowl cut from a sphere of the plane's radius). */
    public record Layer(String block, int level, boolean noisy) {
    }

    /**
     * The layer stack in drawing order (the first layer is the topmost stratum). {@code level} starts at 128 and drops by each layer's
     * fraction of the radius (water by a third less). Earth draws two layers (dirt or sand, then stone or cobblestone five lower). With nothing
     * drawn the plane is a bowl of Dust.
     */
    public static List<Layer> layers(PlaneProfile p, int radius, String biome) {
        List<Layer> out = new ArrayList<>();
        int level = CENTRE_Y;
        boolean drew = false;
        if (p.has(Terms.COLD)) {
            out.add(new Layer("minecraft:packed_ice", CENTRE_Y, false));
            level = CENTRE_Y - floor(p.f(Terms.COLD) * radius);
            drew = true;
        }
        if (p.has(Terms.WATER)) {
            out.add(new Layer("minecraft:water", level, false));
            level -= floor(p.f(Terms.WATER) * radius / 1.5);
            drew = true;
        }
        if (p.has(Terms.TAINT)) {
            out.add(new Layer("thaumaturge:taint_soil", level, true));
            level -= floor(p.f(Terms.TAINT) * radius);
            drew = true;
        }
        if (p.has(Terms.CLOTH)) {
            out.add(new Layer("minecraft:white_wool", level, true));
            level -= floor(p.f(Terms.CLOTH) * radius);
            drew = true;
        }
        if (p.has(Terms.FLESH)) {
            out.add(new Layer("thaumaturge:flesh_block", level, true));
            // the original subtracted the Cloth fraction here (a copy slip); the Flesh fraction is used
            level -= floor(p.f(Terms.FLESH) * radius);
            drew = true;
        }
        if (p.has(Terms.EARTH)) {
            out.add(new Layer(biome.equals("minecraft:desert") ? "minecraft:sand" : "minecraft:dirt", level, true));
            out.add(new Layer(p.amount(Terms.ORDER) >= p.amount(Terms.ENTROPY) ? "minecraft:stone" : "minecraft:cobblestone", level - 5, true));
            level -= floor(p.f(Terms.EARTH) * radius);
            drew = true;
        }
        if (p.has(Terms.FIRE)) {
            out.add(new Layer("minecraft:netherrack", level, true));
            level -= floor(p.f(Terms.FIRE) * radius);
            drew = true;
        }
        if (p.has(Terms.ARMOR)) {
            out.add(new Layer("minecraft:obsidian", level, true));
            level -= floor(p.f(Terms.ARMOR) * radius);
            drew = true;
        }
        if (!drew) {
            out.add(new Layer("thaumichorizons:dust", level, true));
        }
        return out;
    }
}
