package dev.movingcastle.thaumichorizons.planar.cloud;

import dev.movingcastle.thaumichorizons.tools.focus.Liquefaction;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The planar clouds' numbers and tables as pure functions (original {@code TileCloud}, facts 3.6): drop timers, the drop rolls of each kind, the spore
 * planting table, what plasma and acid do to the block below, body sizes. The controller applies the results.
 */
public final class CloudRules {
    /** Cloud bodies planned per plane, at most. */
    public static final int MAX_BODIES = 24;
    /** Highest rain column, as the original's ray trace. */
    public static final int MAX_DOWN = 256;
    /** Block effects and column scans every this many ticks (original: {@code worldTime % 10}). */
    public static final int SCAN_INTERVAL = 10;
    /** Entity effects every this many ticks (original: every tick; damage invulnerability and a 6 s fire make the result the same). */
    public static final int ENTITY_INTERVAL = 5;

    private CloudRules() {
    }

    // ---------------------------------------------------------------- drop timers
    /** The timer a cloud starts with (the original's table value; -1 for kinds that never drop). */
    public static int initialTimer(CloudKind kind) {
        return kind.dropTimer();
    }

    /** Re-arm after a firing: {@code t / 2 + nextInt(t / 2)} (original), -1 for kinds without a timer. */
    public static int rearm(CloudKind kind, Random rnd) {
        int t = kind.dropTimer();
        return t < 0 ? -1 : t / 2 + rnd.nextInt(t / 2);
    }

    // ---------------------------------------------------------------- generation
    /** Bodies of a plane: {@code clamp(round(R / 16 * (0.5 + 2 W)), 1, 24)}, W the qualifying weights summed and capped at 1; 0 when no kind qualifies. */
    public static int bodyCount(int radius, double weightSum, boolean anyKind) {
        if (!anyKind) {
            return 0;
        }
        double w = Math.min(1.0, weightSum);
        int n = (int) Math.round(radius / 16.0 * (0.5 + 2.0 * w));
        return Math.max(1, Math.min(MAX_BODIES, n));
    }

    /** Lowest and highest altitude above the plane's centre: {@code 0.25 R} to {@code 0.55 R}. */
    public static int altitudeLow(int radius) {
        return (int) Math.round(0.25 * radius);
    }

    public static int altitudeHigh(int radius) {
        return (int) Math.round(0.55 * radius);
    }

    /** A flat blob, two layers, ragged edge: relative cells {@code {dx, dy, dz}} (dy 0 and 1). Diameter 5 to 9, two more with Weather at 0.2 or more. */
    public static List<int[]> bodyShape(Random rnd, boolean stormy) {
        int diameter = 5 + rnd.nextInt(5) + (stormy ? 2 : 0);
        double rr = diameter / 2.0 + 0.3;
        int span = (int) Math.ceil(rr);
        List<int[]> out = new ArrayList<>();
        for (int dx = -span; dx <= span; dx++) {
            for (int dz = -span; dz <= span; dz++) {
                double d = Math.hypot(dx, dz);
                double ul = rnd.nextDouble();
                double uu = rnd.nextDouble();
                if (d <= rr * (0.6 + 0.4 * ul) || (dx == 0 && dz == 0)) {
                    out.add(new int[] {dx, 0, dz});
                }
                if (d <= rr * (0.45 + 0.35 * uu) || (dx == 0 && dz == 0)) {
                    out.add(new int[] {dx, 1, dz});
                }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- plasma and acid on the block below
    /** What a plasma or alloy cloud does to the block below. */
    public enum Melt { NONE, FIRE, WATER, DIRT, TNT, AIR }

    /**
     * Plasma and Alloy ({@code TileCloud} cases 1 and 4 on {@code ItemFocusLiquefaction.isMeltableBlock}): burnable things (leaves, plants, vines, snow, web)
     * become fire, ice becomes water (nothing in an ultra-warm dimension), grass becomes dirt, TNT goes off, other flammable blocks catch fire; stone
     * (meltable 6) is not touched by a cloud. Our Liquefaction plan kinds stand in for the original's material tests.
     */
    public static Melt plasma(Liquefaction.Kind kind, boolean flammable, boolean ultraWarm) {
        return switch (kind) {
            case BURN, FIRE -> Melt.FIRE;
            case WATER -> ultraWarm ? Melt.AIR : Melt.WATER;
            case DIRT -> Melt.DIRT;
            case TNT -> Melt.TNT;
            case SMELT -> flammable ? Melt.FIRE : Melt.NONE;
            default -> Melt.NONE;
        };
    }

    /** Acid ({@code TileCloud} case 3): burnable things and other flammable blocks vanish, grass becomes dirt; ice, TNT and stone are not touched. */
    public static Melt acid(Liquefaction.Kind kind, boolean flammable) {
        return switch (kind) {
            case BURN, FIRE -> Melt.AIR;
            case DIRT -> Melt.DIRT;
            case SMELT -> flammable ? Melt.AIR : Melt.NONE;
            default -> Melt.NONE;
        };
    }

    // ---------------------------------------------------------------- default branch (rain on the ground)
    /** Whether the biome rains (temperature at least 0.15 in the original): else the default branch lays snow. */
    public static boolean rains(boolean coldEnoughToSnow) {
        return !coldEnoughToSnow;
    }

    // ---------------------------------------------------------------- drops
    public enum Nugget { GOLD, SILVER, COPPER, TIN, LEAD, QUICKSILVER, IRON }

    /** Alloy cloud, {@code nextInt(75)}: under 6 gold, 12 silver, 20 copper, 30 tin, 40 lead, 50 quicksilver, else iron. */
    public static Nugget alloy(int roll) {
        if (roll < 6) {
            return Nugget.GOLD;
        } else if (roll < 12) {
            return Nugget.SILVER;
        } else if (roll < 20) {
            return Nugget.COPPER;
        } else if (roll < 30) {
            return Nugget.TIN;
        } else if (roll < 40) {
            return Nugget.LEAD;
        } else if (roll < 50) {
            return Nugget.QUICKSILVER;
        }
        return Nugget.IRON;
    }

    /** Tumorous cloud, {@code nextInt(10)}: 0 beef, 1 porkchop, 2 chicken, 3 a fish (cod, salmon, tropical), 4-9 Unidentifiable Meat. */
    public enum Meat { BEEF, PORKCHOP, CHICKEN, COD, SALMON, TROPICAL_FISH, UNIDENTIFIABLE }

    public static Meat tumorous(int roll, int fishRoll) {
        return switch (roll) {
            case 0 -> Meat.BEEF;
            case 1 -> Meat.PORKCHOP;
            case 2 -> Meat.CHICKEN;
            case 3 -> switch (fishRoll) {
                case 0 -> Meat.COD;
                case 1 -> Meat.SALMON;
                default -> Meat.TROPICAL_FISH;
            };
            default -> Meat.UNIDENTIFIABLE;
        };
    }

    /** Vis cloud, {@code nextInt(6)}: 1 fire, 2 order, 3 entropy, 4 air, 5 earth, else water (the primals' registry names). */
    public static String visPrimal(int roll) {
        return switch (roll) {
            case 1 -> "ignis";
            case 2 -> "ordo";
            case 3 -> "perditio";
            case 4 -> "aer";
            case 5 -> "terra";
            default -> "aqua";
        };
    }

    /** Glyph cloud: an experience orb worth {@code nextInt(4)} (0 to 3; zero spawns nothing here). */
    public static int glyphXp(int roll) {
        return roll;
    }

    // ---------------------------------------------------------------- spore planting
    /** What a spore cloud does to the block it has found below: places {@code block} at the target (above the block below) or, for {@code replaceBelow}, in its place. */
    public record Plant(String block, boolean replaceBelow) {
    }

    /**
     * The spore table for a block below, from its category (one of {@code farmland, dirt, stone, grass, sand, soul_sand}), with the random draws as a
     * source ({@code rnd}); null when it plants nothing. Names are vanilla block ids, or {@code tt:greatwood_sapling}, {@code tt:silverwood_sapling},
     * {@code tt:shimmerleaf}, {@code tt:cinderpearl}, {@code tt:vishroom} for Thaumaturge's plants.
     * <p>The original's farmland case lacks its {@code break}s (carrots and potatoes are overwritten by wheat): the fall-through is fixed here, so
     * stems take 2 of 8 and carrots, potatoes and wheat the rest.
     */
    public static Plant spore(String below, Random rnd) {
        switch (below) {
            case "farmland": {
                String b = switch (rnd.nextInt(8)) {
                    case 1 -> "minecraft:pumpkin_stem";
                    case 2 -> "minecraft:melon_stem";
                    case 3 -> "minecraft:carrots";
                    case 4 -> "minecraft:potatoes";
                    default -> "minecraft:wheat";
                };
                return new Plant(b, false);
            }
            case "dirt":
                return new Plant(rnd.nextInt(10) == 4 ? "minecraft:mycelium" : "minecraft:grass_block", true);
            case "stone":
                return new Plant(rnd.nextInt(3) == 1 ? "minecraft:brown_mushroom" : "minecraft:red_mushroom", false);
            case "grass": {
                int plant = rnd.nextInt(1000);
                if (plant == 666) {
                    return new Plant("tt:silverwood_sapling", false);
                } else if (plant < 750) {
                    return new Plant(switch (rnd.nextInt(14)) {
                        case 0 -> "minecraft:short_grass";
                        case 1 -> "minecraft:fern";
                        case 2 -> "minecraft:dandelion";
                        case 3, 4 -> "minecraft:poppy";
                        case 5 -> "minecraft:blue_orchid";
                        case 6 -> "minecraft:allium";
                        case 7 -> "minecraft:azure_bluet";
                        case 8 -> "minecraft:red_tulip";
                        case 9 -> "minecraft:orange_tulip";
                        case 10 -> "minecraft:white_tulip";
                        case 11 -> "minecraft:pink_tulip";
                        case 12 -> "minecraft:oxeye_daisy";
                        default -> "minecraft:sugar_cane";
                    }, false);
                } else if (plant < 950) {
                    int sapling = rnd.nextInt(100);
                    if (sapling < 10) {
                        return new Plant("tt:greatwood_sapling", false);
                    }
                    String s = sapling < 25 ? "oak" : sapling < 40 ? "spruce" : sapling < 55 ? "birch" : sapling < 70 ? "jungle" : sapling < 85 ? "acacia" : "dark_oak";
                    return new Plant("minecraft:" + s + "_sapling", false);
                } else if (plant < 975) {
                    return new Plant("tt:shimmerleaf", false);
                }
                return new Plant("tt:vishroom", false);
            }
            case "sand":
                return new Plant(rnd.nextInt(10) == 4 ? "tt:cinderpearl" : "minecraft:cactus", false);
            case "soul_sand":
                return new Plant("minecraft:nether_wart", false);
            default:
                return null;
        }
    }

    /** The spore table's category of a block id (the original tested these exact blocks; podzol and mycelium count as stone). */
    public static String sporeCategory(String blockId) {
        return switch (blockId) {
            case "minecraft:farmland" -> "farmland";
            case "minecraft:dirt", "minecraft:coarse_dirt", "minecraft:rooted_dirt" -> "dirt";
            case "minecraft:stone", "minecraft:mycelium", "minecraft:podzol" -> "stone";
            case "minecraft:grass_block" -> "grass";
            case "minecraft:sand", "minecraft:red_sand" -> "sand";
            case "minecraft:soul_sand", "minecraft:soul_soil" -> "soul_sand";
            default -> "";
        };
    }

    // ---------------------------------------------------------------- column packing (server to client)
    /** Packs one cloud column for the sync packet: local x and z (4 bits each), y (9 bits), kind (4 bits), height down (9 bits). */
    public static int pack(int lx, int lz, int y, int kind, int down) {
        return (lx & 15) | (lz & 15) << 4 | ((y + 64) & 511) << 8 | (kind & 15) << 17 | (Math.min(down, 511) & 511) << 21;
    }

    public static int packedX(int v) {
        return v & 15;
    }

    public static int packedZ(int v) {
        return (v >> 4) & 15;
    }

    public static int packedY(int v) {
        return ((v >> 8) & 511) - 64;
    }

    public static int packedKind(int v) {
        return (v >> 17) & 15;
    }

    public static int packedDown(int v) {
        return (v >> 21) & 511;
    }
}
