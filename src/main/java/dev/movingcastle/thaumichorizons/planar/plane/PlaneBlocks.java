package dev.movingcastle.thaumichorizons.planar.plane;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Block id to default state for the generator, cached; an id that is not registered falls back to stone (never to a crash in a worker thread). */
public final class PlaneBlocks {
    private static final Map<String, BlockState> CACHE = new ConcurrentHashMap<>();

    private PlaneBlocks() {
    }

    public static BlockState state(String id) {
        BlockState cached = CACHE.get(id);
        if (cached != null) {
            return cached;
        }
        BlockState found = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).map(Block::defaultBlockState).orElse(Blocks.STONE.defaultBlockState());
        CACHE.put(id, found);
        return found;
    }

    /** True when the id names a registered block (tests). */
    public static boolean exists(String id) {
        return BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(id));
    }

    public static BlockState snow() {
        return Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2);
    }
}
