package dev.movingcastle.thaumichorizons.planar.plane;

import dev.movingcastle.thaumichorizons.planar.block.SpikeBlock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Feature key (see {@link PlaneFeatures.Cell}) to block state, cached. Unknown keys fall back to stone through {@link PlaneBlocks}. */
public final class FeatureStates {
    private static final Map<String, BlockState> CACHE = new ConcurrentHashMap<>();

    private FeatureStates() {
    }

    /** The registry id of a key without a facing suffix. */
    public static String blockId(String key) {
        return switch (key) {
            case "eye" -> "thaumichorizons:eye_cluster";
            case "bone" -> "thaumichorizons:bone";
            case "flesh" -> "thaumichorizons:lump_of_flesh";
            case "dust" -> "thaumichorizons:dust";
            case "deep" -> "thaumichorizons:deep_crystal";
            case "fossil" -> "thaumichorizons:primordial_fossil";
            case "spike_metal" -> "thaumichorizons:metal_spike";
            case "spike_wood" -> "thaumichorizons:wooden_spike";
            case "spike_tooth" -> "thaumichorizons:tooth";
            case "water" -> "minecraft:water";
            case "lava" -> "minecraft:lava";
            case "air" -> "minecraft:air";
            default -> key.startsWith("crystal_") || dev.movingcastle.thaumichorizons.planar.cloud.CloudKind.isCloudKey(key) ? "thaumichorizons:" + key : key;
        };
    }

    public static BlockState state(String key) {
        BlockState s = CACHE.get(key);
        if (s != null) {
            return s;
        }
        int at = key.indexOf('@');
        String base = at < 0 ? key : key.substring(0, at);
        if (base.equals("air")) {
            s = Blocks.AIR.defaultBlockState();
        } else {
            s = PlaneBlocks.state(blockId(base));
            if (at >= 0 && s.hasProperty(SpikeBlock.FACING)) {
                s = s.setValue(SpikeBlock.FACING, Direction.byName(key.substring(at + 1)));
            }
        }
        CACHE.put(key, s);
        return s;
    }
}
