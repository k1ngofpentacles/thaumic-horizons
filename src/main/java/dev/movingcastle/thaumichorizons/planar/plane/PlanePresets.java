package dev.movingcastle.thaumichorizons.planar.plane;

import java.util.List;
import java.util.Map;

/**
 * The plane presets: three recipes of the stub-generation previews (forge, storm, charnel) and a large one, as host aspect amounts.
 * Read by the plane tests; the command that used them lives in Interstice.
 */
public final class PlanePresets {
    private static final List<String> PRESETS = List.of("forge", "storm", "charnel", "huge");

    private PlanePresets() {
    }

    /** The preset names, in order. */
    public static List<String> names() {
        return PRESETS;
    }

    /** Host aspect amounts of a preset (the preview sheets' recipes, in host aspects); null for an unknown name. */
    public static Map<String, Integer> preset(String name) {
        return switch (name) {
            case "forge" -> Map.of("ignis", 16, "metallum", 16, "terra", 12, "potentia", 8, "vinculum", 6, "instrumentum", 12);
            case "storm" -> Map.of("terra", 34, "aer", 30, "herba", 16, "vitreus", 14, "lux", 8, "victus", 10);
            case "charnel" -> Map.of("bestia", 36, "mortuus", 27, "forbiddenmagic:corpus", 21, "desiderium", 12, "sensus", 12, "aversio", 10, "alienis", 8, "perditio", 6, "terra", 20);
            case "huge" -> Map.of("terra", 120, "aqua", 60, "herba", 60, "ignis", 30, "lux", 30, "victus", 30);
            default -> null;
        };
    }
}
