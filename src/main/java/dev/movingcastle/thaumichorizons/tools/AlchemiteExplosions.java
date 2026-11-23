package dev.movingcastle.thaumichorizons.tools;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.nodes.NodeModifier;
import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;

/**
 * The alchemite blast (original {@code ExplosionAlchemite}). The ray set is vanilla's with radius 5; what differs:
 * <ul>
 * <li>aura nodes take no resistance from the rays (they are always in the blast);</li>
 * <li>entity damage is the dissolve formula {@code (d^2 + d) / 2 * 16 * 10 + 1}, twice vanilla's multiplier, from
 * {@link Calculator}; creatures it kills drop Thaumaturge's crystals (the host's liquid death rule on the dissolve damage type);</li>
 * <li>every block in the blast that has aspects gives crystals instead of its drops (one stack per aspect, one crystal per point), at
 * its centre; blocks without aspects drop as normal; a node is destroyed (crystals of its own aspects), starts fading, or goes
 * unstable.</li>
 * </ul>
 * The conversion runs on {@link ExplosionEvent.Detonate}, which fires before the entity damage; the damage calculator therefore
 * reads each entity's cover from a snapshot taken at the same moment, so the destroyed blocks do not remove their own shelter.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class AlchemiteExplosions {
    public static final float RADIUS = 5.0F;
    /** Original node outcomes: below the first value the node is destroyed, below the second it starts fading, otherwise it goes unstable. */
    public static final float NODE_DESTROYED = 0.25F;
    public static final float NODE_FADING = 0.5F;

    private AlchemiteExplosions() {
    }

    /** What the explosion does to blocks and victims; one per primed alchemite. */
    public static final class Calculator extends ExplosionDamageCalculator {
        private final Map<Integer, Float> cover = new HashMap<>();

        void snapshot(Explosion explosion, List<Entity> entities) {
            this.cover.clear();
            for (Entity entity : entities) {
                this.cover.put(entity.getId(), Explosion.getSeenPercent(explosion.center(), entity));
            }
        }

        @Override
        public Optional<Float> getBlockExplosionResistance(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state, FluidState fluid) {
            if (state.is(TTBlocks.NODE.get())) {
                return Optional.empty();
            }
            return super.getBlockExplosionResistance(explosion, level, pos, state, fluid);
        }

        @Override
        public float getEntityDamageAmount(Explosion explosion, Entity entity) {
            float size = explosion.radius() * 2.0F;
            Vec3 centre = explosion.center();
            double fraction = Math.sqrt(entity.distanceToSqr(centre)) / size;
            double seen = this.cover.getOrDefault(entity.getId(), Explosion.getSeenPercent(centre, entity));
            double d = (1.0 - fraction) * seen;
            return (int) ((d * d + d) / 2.0 * 16.0 * size + 1.0);
        }
    }

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (event.getExplosion().getDirectSourceEntity() instanceof PrimedAlchemite primed && event.getLevel() instanceof ServerLevel level) {
            primed.calculator().snapshot(event.getExplosion(), event.getAffectedEntities());
            convert(level, event.getExplosion(), level.random);
        }
    }

    /**
     * Converts the blocks of an alchemite explosion as above and removes them from the explosion's own list, so vanilla does not drop
     * them a second time. Blocks left in the list are the ones without aspects.
     */
    public static void convert(ServerLevel level, Explosion explosion, RandomSource random) {
        List<BlockPos> all = new ArrayList<>(explosion.getToBlow());
        List<BlockPos> rest = new ArrayList<>();
        for (BlockPos pos : all) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            Vec3 centre = Vec3.atCenterOf(pos);
            if (state.is(TTBlocks.NODE.get())) {
                node(level, pos, centre, random.nextFloat());
                continue;
            }
            AspectList aspects = AspectDrops.aspectsOf(state);
            if (aspects.isEmpty()) {
                rest.add(pos);
                continue;
            }
            AspectDrops.spawn(level, centre, aspects, 1);
            state.onBlockExploded(level, pos, explosion);
        }
        explosion.clearToBlow();
        explosion.getToBlow().addAll(rest);
    }

    /** Original node outcomes (page text: "not a good idea"). */
    public static void node(ServerLevel level, BlockPos pos, Vec3 centre, float r) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof BlockEntityNode node)) {
            return;
        }
        if (r < NODE_DESTROYED) {
            AspectDrops.spawn(level, centre, node.getAspects(), 1);
            level.removeBlock(pos, false);
        } else if (r < NODE_FADING) {
            node.setNodeModifier(NodeModifier.FADING);
            node.nodeChange();
        } else {
            node.setNodeModifier(null);
            node.setNodeType(NodeType.UNSTABLE);
            node.nodeChange();
        }
    }
}
