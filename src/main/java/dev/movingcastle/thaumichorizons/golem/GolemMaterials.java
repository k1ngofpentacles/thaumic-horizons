package dev.movingcastle.thaumichorizons.golem;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * Block to golem type (replaces the original's {@code Material}; facts 5.2, host facts 4). First match wins, in {@link #ORDER}: the
 * block tags {@code thaumichorizons:golem_material/<type>} (generated, datapack-overridable), then the block's sound type, then ROCK.
 * Resolved once per {@link Block} and cached; the cache is dropped when tags reload.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class GolemMaterials {
    /** Specific types first; GRASS before DIRT (the dirt tag also lists grass blocks), ROCK is the default. */
    private static final GolemType[] ORDER = {GolemType.CACTUS, GolemType.TNT, GolemType.CAKE, GolemType.WEB, GolemType.REDSTONE,
            GolemType.METAL, GolemType.CLAY, GolemType.ICE, GolemType.SAND, GolemType.CLOTH, GolemType.GRASS, GolemType.WOOD,
            GolemType.PLANT, GolemType.DIRT, GolemType.ROCK};
    private static final Map<GolemType, TagKey<Block>> TAGS = new EnumMap<>(GolemType.class);
    private static final Map<Block, GolemType> CACHE = new ConcurrentHashMap<>();
    /** Non-cubic blocks that may be animated anyway (original whitelist: cake, cactus, glass, ice, cobweb). */
    private static final TagKey<Block> GLASS = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "glass_blocks"));
    private static final TagKey<Block> ICE = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("ice"));

    static {
        for (GolemType t : GolemType.values()) {
            TAGS.put(t, t.tag());
        }
    }

    private GolemMaterials() {
    }

    @SubscribeEvent
    public static void onTags(TagsUpdatedEvent event) {
        CACHE.clear();
    }

    /** The type a block makes (ROCK when nothing matches). */
    public static GolemType of(BlockState state) {
        return CACHE.computeIfAbsent(state.getBlock(), b -> resolve(b.defaultBlockState()));
    }

    private static GolemType resolve(BlockState state) {
        for (GolemType t : ORDER) {
            if (state.is(TAGS.get(t))) {
                return t;
            }
        }
        SoundType s = state.getSoundType();
        if (s == SoundType.WOOD || s == SoundType.NETHER_WOOD || s == SoundType.BAMBOO_WOOD || s == SoundType.CHERRY_WOOD
                || s == SoundType.HANGING_SIGN) {
            return GolemType.WOOD;
        }
        if (s == SoundType.GRASS || s == SoundType.MOSS || s == SoundType.AZALEA_LEAVES || s == SoundType.VINE || s == SoundType.CROP
                || s == SoundType.SWEET_BERRY_BUSH) {
            return GolemType.PLANT;
        }
        if (s == SoundType.GRAVEL || s == SoundType.MUD || s == SoundType.ROOTED_DIRT) {
            return GolemType.DIRT;
        }
        if (s == SoundType.METAL || s == SoundType.COPPER || s == SoundType.NETHERITE_BLOCK || s == SoundType.ANVIL
                || s == SoundType.CHAIN || s == SoundType.LANTERN) {
            return GolemType.METAL;
        }
        if (s == SoundType.WOOL) {
            return GolemType.CLOTH;
        }
        if (s == SoundType.SAND || s == SoundType.SOUL_SAND || s == SoundType.SOUL_SOIL) {
            return GolemType.SAND;
        }
        if (s == SoundType.SNOW || s == SoundType.POWDER_SNOW) {
            return GolemType.ICE;
        }
        return GolemType.ROCK;
    }

    /**
     * Whether a block may be animated (original: solid cubic, no tile entity, not unbreakable, plus a whitelist). Replaces the
     * original's TC4 cosmetic-block and {@code md == 7} catch-alls (deviation).
     */
    public static boolean valid(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.isAir() || state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0.0F || !state.getFluidState().isEmpty()) {
            return false;
        }
        return state.isCollisionShapeFullBlock(level, pos) || state.isSolidRender(level, pos) || whitelisted(state);
    }

    private static boolean whitelisted(BlockState state) {
        return state.is(Blocks.CAKE) || state.is(Blocks.CACTUS) || state.is(Blocks.COBWEB) || state.is(GLASS) || state.is(ICE);
    }
}
