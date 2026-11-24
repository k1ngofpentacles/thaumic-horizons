package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeData;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Activated by redstone: adds {@link PlanarMath#AMPLIFIER_BOOST} base vis of every aspect to its energized node and takes it back when
 * it stops. Every 50 active ticks, by how many of the node's four side amplifiers are active: two or more zap what is near, three or
 * more leak flux, four turn the node into a planar rift. Idle (unpowered, never activated) amplifiers do no work.
 * <p>No extra charge for the +10, as the original; the host refill draws chunk vis for the raised base.
 */
public final class TransductionAmplifierBlockEntity extends BlockEntity {
    public static final int EFFECT_INTERVAL = 50;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private boolean activated;
    private int ticks;

    public TransductionAmplifierBlockEntity(BlockPos pos, BlockState state) {
        super(THPlanar.AMPLIFIER_BE.get(), pos, state);
    }

    public boolean isActivated() {
        return this.activated;
    }

    public int ticks() {
        return this.ticks;
    }

    private Direction facing() {
        return this.getBlockState().getValue(TransductionAmplifierBlock.FACING);
    }

    @Nullable
    private BlockEntityNode node() {
        if (this.level == null || !this.level.isLoaded(this.worldPosition.relative(this.facing()))) {
            return null;
        }
        return this.level.getBlockEntity(this.worldPosition.relative(this.facing())) instanceof BlockEntityNode n && n.isEnergized() ? n : null;
    }

    /** Match the redstone signal: activate (boost the node) or deactivate (take the boost back). */
    public void refresh() {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        boolean powered = this.getBlockState().getValue(TransductionAmplifierBlock.POWERED);
        if (powered && !this.activated) {
            BlockEntityNode node = this.node();
            if (node == null) {
                return;
            }
            apply(node, PlanarMath.AMPLIFIER_BOOST);
            this.activated = true;
            this.ticks = 0;
            this.setChanged();
        } else if (!powered && this.activated) {
            this.deactivate();
        }
    }

    /** Takes the boost back (powered off, amplifier removed, node de-energized). */
    public void deactivate() {
        if (!this.activated) {
            return;
        }
        this.activated = false;
        BlockEntityNode node = this.node();
        if (node != null) {
            apply(node, -PlanarMath.AMPLIFIER_BOOST);
        }
        this.setChanged();
    }

    /** Raises (or lowers) the node's base by {@code delta} per aspect; the stock follows up on a raise (no extra charge, as the original) and is capped on a lowering. */
    public static void apply(BlockEntityNode node, int delta) {
        AspectList base = delta > 0 ? PlanarMath.raised(node.getAspectsBase(), delta) : PlanarMath.lowered(node.getAspectsBase(), -delta);
        AspectList stock = delta > 0 ? PlanarMath.raised(node.getAspects(), delta) : PlanarMath.clampedTo(node.getAspects(), base);
        node.applyNodeData(new NodeData(node.getNodeType(), Optional.ofNullable(node.getNodeModifier()), stock, base));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TransductionAmplifierBlockEntity be) {
        if (!be.activated || !(level instanceof ServerLevel server)) {
            return;
        }
        if (be.ticks++ % EFFECT_INTERVAL == 0) {
            be.effects(server, pos);
        }
    }

    /** How many of the four side amplifiers of the node at {@code node} are active. */
    public static int activeSides(Level level, BlockPos node) {
        int n = 0;
        for (Direction side : SIDES) {
            BlockPos p = node.relative(side);
            BlockState s = level.getBlockState(p);
            if (s.is(THPlanar.TRANSDUCTION_AMPLIFIER.get()) && s.getValue(TransductionAmplifierBlock.FACING) == side.getOpposite()
                    && level.getBlockEntity(p) instanceof TransductionAmplifierBlockEntity amp && amp.activated) {
                n++;
            }
        }
        return n;
    }

    /** The 50-tick effects (public so tests can run one). */
    public void effects(ServerLevel level, BlockPos pos) {
        BlockEntityNode node = this.node();
        if (node == null) {
            this.deactivate();
            return;
        }
        BlockPos nodePos = pos.relative(this.facing());
        int sides = activeSides(level, nodePos);
        if (PlanarMath.makesRift(sides)) {
            this.makeRift(level, nodePos, node);
            return;
        }
        if (PlanarMath.leaksFlux(sides) && level.random.nextInt(4) == 2) {
            int dx = level.random.nextInt(16) - 8;
            int dy = level.random.nextInt(16) - 8;
            int dz = level.random.nextInt(16) - 8;
            BlockPos at = pos.offset(dx, dy, dz);
            if (level.isLoaded(at) && level.getBlockState(at).isAir()) {
                zap(level, Vec3.atCenterOf(pos), Vec3.atCenterOf(at));
                level.setBlock(at, (dy > 0 ? TTBlocks.FLUX_GAS.get() : TTBlocks.FLUX_GOO.get()).defaultBlockState(), 3);
            }
        }
        if (PlanarMath.zapsNearby(sides)) {
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(10.0))) {
                zap(level, Vec3.atCenterOf(pos), target.position().add(0.0, target.getBbHeight() / 2.0, 0.0));
                target.hurt(level.damageSources().magic(), 4.0F);
            }
        }
    }

    /** The fourth amplifier: the node becomes a rift holding the node's original aspects (compounds kept), its boost taken back first. */
    private void makeRift(ServerLevel level, BlockPos nodePos, BlockEntityNode node) {
        AspectList aspects = node.getAspectsBaseOriginal() != null ? node.getAspectsBaseOriginal() : node.getAspectsBase();
        // the boosts come off the node first so nothing is left behind if the node block survives
        for (Direction side : SIDES) {
            if (level.getBlockEntity(nodePos.relative(side)) instanceof TransductionAmplifierBlockEntity amp) {
                amp.deactivate();
            }
        }
        level.setBlock(nodePos, THPlanar.PLANAR_VORTEX.get().defaultBlockState(), 3);
        if (level.getBlockEntity(nodePos) instanceof RiftBlockEntity rift) {
            rift.setAspects(aspects);
        }
        level.playSound(null, nodePos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 0.6F, 1.6F);
    }

    private static void zap(ServerLevel level, Vec3 from, Vec3 to) {
        int steps = Math.max(2, (int) from.distanceTo(to) * 2);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, from.x + (to.x - from.x) * t, from.y + (to.y - from.y) * t, from.z + (to.z - from.z) * t, 1,
                    0.05, 0.05, 0.05, 0.0);
        }
        level.playSound(null, BlockPos.containing(from), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.3F, 2.0F);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Activated", this.activated);
        tag.putInt("Ticks", this.ticks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.activated = tag.getBoolean("Activated");
        this.ticks = tag.getInt("Ticks");
    }
}
