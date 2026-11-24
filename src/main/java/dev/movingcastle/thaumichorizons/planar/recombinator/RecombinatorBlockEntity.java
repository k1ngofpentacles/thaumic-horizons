package dev.movingcastle.thaumichorizons.planar.recombinator;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.aspect.AspectCombinations;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockNodeStabilizer;
import com.leclowndu93150.thaumaturge.content.aura.node.NodeData;
import com.leclowndu93150.thaumaturge.content.effect.Effects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneConfig;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Teleological Recombinator (original {@code TileRecombinator}). Powered, it warms up for 50 ticks, then every
 * {@code recombinatorInterval} ticks (20 by default; the original tried every tick) it looks at a random block near it and, when that is another
 * node that is not locked, fuses one aspect of the node directly below with one drained from the other (see {@link RecombinatorLogic}).
 * Unpowered with a spent warm-up it does nothing at all.
 */
public final class RecombinatorBlockEntity extends BlockEntity {
    /** The warm-up count: rises while powered up to {@code WARMUP + 1}, falls by one per tick otherwise. */
    private int count;
    private int sinceAttempt;
    /** Merge attempts made since the block entity was created (not saved; the tests count them). */
    private int attempts;

    public RecombinatorBlockEntity(BlockPos pos, BlockState state) {
        super(THPlanar.RECOMBINATOR_BE.get(), pos, state);
    }

    public int count() {
        return this.count;
    }

    public int attempts() {
        return this.attempts;
    }

    public boolean isActive() {
        return this.getBlockState().getValue(RecombinatorBlock.POWERED);
    }

    /** How far through its warm-up the device is, 0 to 1 (the renderer's bob and spark strength). */
    public float warmth() {
        return Math.min(1.0F, this.count / (float) RecombinatorLogic.WARMUP);
    }

    // ---------------------------------------------------------------- tick
    public static void tick(Level level, BlockPos pos, BlockState state, RecombinatorBlockEntity be) {
        boolean powered = state.getValue(RecombinatorBlock.POWERED);
        if (!powered && be.count == 0) {
            return;
        }
        if (powered) {
            if (be.count <= RecombinatorLogic.WARMUP) {
                be.count++;
                if (be.count > RecombinatorLogic.WARMUP && !level.isClientSide()) {
                    be.setChanged();
                }
            }
        } else {
            if (be.count > RecombinatorLogic.WARMUP) {
                be.count = RecombinatorLogic.WARMUP;
            }
            be.count--;
            if (be.count == 0 && !level.isClientSide()) {
                be.setChanged();
            }
        }
        if (level instanceof ServerLevel server) {
            if (powered && be.count > RecombinatorLogic.WARMUP && node(server, pos) != null && ++be.sinceAttempt >= PlaneConfig.recombinatorInterval()) {
                be.sinceAttempt = 0;
                be.attempt(server, pos);
            }
        } else if (powered && be.count > RecombinatorLogic.WARMUP / 2 && level.random.nextInt(3) == 0) {
            be.sparks(level, pos);
        }
    }

    @Nullable
    private static BlockEntityNode node(Level level, BlockPos pos) {
        return level.getBlockEntity(pos.below()) instanceof BlockEntityNode n && !n.isEnergized() ? n : null;
    }

    /** Vanilla electric sparks round the hanging pearl; when a node is below, a few more drift down to it (the original's beam). */
    private void sparks(Level level, BlockPos pos) {
        double x = pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.3;
        double z = pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.3;
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, x, pos.getY() + 0.55, z, (level.random.nextDouble() - 0.5) * 0.08, (level.random.nextDouble() - 0.3) * 0.08,
                (level.random.nextDouble() - 0.5) * 0.08);
        if (node(level, pos) != null) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 0.0, -0.12, 0.0);
        }
    }

    // ---------------------------------------------------------------- one merge attempt
    /** One attempt (public so tests can run one): a random block near the recombinator; a node there that is not locked is drawn on. */
    public void attempt(ServerLevel level, BlockPos pos) {
        this.attempts++;
        BlockEntityNode own = node(level, pos);
        if (own == null) {
            return;
        }
        int[] o = RecombinatorLogic.offset(level.random);
        if (RecombinatorLogic.isSelf(o)) {
            return;
        }
        attemptAt(level, pos, pos.offset(o[0], o[1], o[2]), own);
    }

    /** The attempt against a chosen block (the tests aim it). Returns true when a merge happened. */
    public boolean attemptAt(ServerLevel level, BlockPos pos, BlockPos otherPos, BlockEntityNode own) {
        if (!level.isLoaded(otherPos) || !(level.getBlockEntity(otherPos) instanceof BlockEntityNode other) || other == own) {
            return false;
        }
        if (isLocked(level, otherPos) || other.getAspects().isEmpty()) {
            return false;
        }
        HolderLookup.Provider registries = level.registryAccess();
        List<Holder<IAspect>> mine = own.getAspectsBase().entries().stream().map(AspectInstance::aspect).toList();
        List<Holder<IAspect>> theirs = other.getAspectsBase().entries().stream().map(AspectInstance::aspect).toList();
        List<Holder<IAspect>> candidates = RecombinatorLogic.candidates(mine, theirs, h -> h.value().isPrimal(), (a, b) -> AspectCombinations.result(registries, a, b));
        if (candidates.isEmpty()) {
            return false;
        }
        Holder<IAspect> product = candidates.get(level.random.nextInt(candidates.size()));
        List<Holder<IAspect>> parts = product.value().components();
        if (parts.size() != 2 || product.unwrapKey().isEmpty() || parts.get(0).unwrapKey().isEmpty() || parts.get(1).unwrapKey().isEmpty()) {
            return false;
        }
        RecombinatorLogic.Merged<ResourceKey<IAspect>> m = RecombinatorLogic.merge(map(own.getAspectsBase()), map(own.getAspects()), map(other.getAspectsBase()),
                map(other.getAspects()), product.unwrapKey().get(), parts.get(0).unwrapKey().get(), parts.get(1).unwrapKey().get(), RecombinatorLogic.drainsOtherBase(level.random));
        own.applyNodeData(new NodeData(own.getNodeType(), Optional.ofNullable(own.getNodeModifier()), list(registries, m.ownCurrent()), list(registries, m.ownBase())));
        other.applyNodeData(new NodeData(other.getNodeType(), Optional.ofNullable(other.getNodeModifier()), list(registries, m.otherCurrent()), list(registries, m.otherBase())));
        level.playSound(null, otherPos, TTSounds.ZAP.get(), SoundSource.BLOCKS, 0.1F, 1.2F + level.random.nextFloat() * 0.2F);
        Effects.arcBolt(level, Vec3.atCenterOf(otherPos)).to(Vec3.atCenterOf(pos.below())).width(0.3F).send();
        return true;
    }

    /** The host's lock, which has no public getter: the block under the node is a Node Stabilizer and has no redstone signal (the host's {@code checkLock}). */
    public static boolean isLocked(Level level, BlockPos nodePos) {
        BlockPos below = nodePos.below();
        return !level.hasNeighborSignal(below) && level.getBlockState(below).getBlock() instanceof BlockNodeStabilizer;
    }

    private static Map<ResourceKey<IAspect>, Integer> map(AspectList list) {
        Map<ResourceKey<IAspect>, Integer> m = new LinkedHashMap<>();
        for (AspectInstance e : list.entries()) {
            e.aspect().unwrapKey().ifPresent(k -> m.merge(k, e.amount(), Integer::sum));
        }
        return m;
    }

    private static AspectList list(HolderLookup.Provider registries, Map<ResourceKey<IAspect>, Integer> m) {
        List<AspectInstance> entries = new ArrayList<>();
        var lookup = registries.lookupOrThrow(IAspect.REGISTRY_KEY);
        m.forEach((k, v) -> {
            if (v > 0) {
                lookup.get(k).ifPresent(h -> entries.add(new AspectInstance(h, v)));
            }
        });
        return AspectList.ofEntries(entries);
    }

    // ---------------------------------------------------------------- save and sync
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Count", this.count);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.count = tag.getInt("Count");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
