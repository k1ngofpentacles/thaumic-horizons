package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * While powered, scans 10 blocks along its facing every 5 ticks for the first thing the beam meets. A hungry host node it hits is held at
 * NORMAL ({@link NodeHolds}); a planar rift counts one more beam. Unpowered and unaimed it does nothing at all (the ticker returns at once).
 */
public final class VortexAttenuatorBlockEntity extends BlockEntity {
    public static final int SCAN_INTERVAL = 5;
    /** The cerulean of the beam, 0x0080FF. */
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(0.0F, 0.5F, 1.0F), 1.2F);

    @Nullable
    private BlockPos target;
    private boolean targetIsRift;
    /** The held node's real type, saved so a reload (or a crash) cannot lose a hungry node. */
    @Nullable
    private NodeType heldOriginal;
    private boolean dirty = true;
    /** False after a load until the first scan has registered the beam with its target again. */
    private boolean registered;
    /** Client: distance of the beam's end (0 = no beam). */
    public int beamLength;

    public VortexAttenuatorBlockEntity(BlockPos pos, BlockState state) {
        super(THPlanar.ATTENUATOR_BE.get(), pos, state);
    }

    @Nullable
    public BlockPos target() {
        return this.target;
    }

    /** Called when the redstone or the aim changed: scan at the next tick. */
    public void wake() {
        this.dirty = true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VortexAttenuatorBlockEntity be) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        boolean powered = state.getValue(VortexAttenuatorBlock.POWERED);
        if (!powered && be.target == null) {
            return;
        }
        if (!be.dirty && (server.getGameTime() + pos.hashCode()) % SCAN_INTERVAL != 0) {
            return;
        }
        be.dirty = false;
        be.scan(server, pos, state, powered);
    }

    /** What lies at one cell of the beam. {@code known} is a node this attenuator holds (it is NORMAL now but still the target). */
    static PlanarMath.Cell classify(ServerLevel level, BlockPos p, @Nullable BlockPos known) {
        if (!level.isLoaded(p)) {
            return PlanarMath.Cell.BLOCKER;
        }
        BlockEntity be = level.getBlockEntity(p);
        if (be instanceof RiftBlockEntity) {
            return PlanarMath.Cell.TARGET;
        }
        if (be instanceof BlockEntityNode node) {
            return node.getNodeType() == NodeType.HUNGRY || NodeHolds.isHeld(level, p) || p.equals(known) ? PlanarMath.Cell.TARGET
                    : PlanarMath.Cell.BLOCKER;
        }
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() ? PlanarMath.Cell.EMPTY : PlanarMath.Cell.BLOCKER;
    }

    /** The beam's first target for an aim: a planar rift or a hungry (or already held) host node within 10 blocks, null when something else comes first. */
    @Nullable
    public static BlockPos findTarget(ServerLevel level, BlockPos pos, BlockState state, @Nullable BlockPos known) {
        Direction dir = state.getValue(VortexAttenuatorBlock.FACING);
        int d = PlanarMath.firstTarget(PlanarMath.ATTENUATOR_RANGE, i -> classify(level, pos.relative(dir, i), known));
        return d == 0 ? null : pos.relative(dir, d);
    }

    private void scan(ServerLevel level, BlockPos pos, BlockState state, boolean powered) {
        BlockPos hit = powered ? findTarget(level, pos, state, this.heldOriginal != null ? this.target : null) : null;
        boolean same = hit != null && hit.equals(this.target);
        if (same && this.registered) {
            return;
        }
        if (hit == null && this.target == null) {
            return;
        }
        if (!same) {
            this.release(level);
        }
        if (hit != null) {
            BlockEntity be = level.getBlockEntity(hit);
            if (be instanceof RiftBlockEntity rift) {
                rift.addBeamer(pos);
                this.targetIsRift = true;
                this.heldOriginal = null;
            } else if (be instanceof BlockEntityNode node) {
                this.heldOriginal = NodeHolds.acquire(level, hit, pos, node, this.heldOriginal);
                this.targetIsRift = false;
            } else {
                hit = null;
            }
        }
        this.target = hit;
        this.registered = hit != null;
        this.beamLength = hit == null ? 0 : (int) Math.round(Math.sqrt(pos.distSqr(hit)));
        this.sync();
    }

    /** Stops holding whatever the beam holds. */
    private void release(ServerLevel level) {
        BlockPos pos = this.worldPosition;
        if (this.target != null) {
            if (this.targetIsRift) {
                if (level.isLoaded(this.target) && level.getBlockEntity(this.target) instanceof RiftBlockEntity rift) {
                    rift.removeBeamer(pos);
                }
            } else {
                NodeHolds.release(level, this.target, pos);
            }
        }
        this.target = null;
        this.targetIsRift = false;
        this.heldOriginal = null;
        this.registered = false;
    }

    @Override
    public void setRemoved() {
        if (this.level instanceof ServerLevel server) {
            this.release(server);
        }
        super.setRemoved();
    }

    private void sync() {
        if (this.level != null && !this.level.isClientSide()) {
            this.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    /** Client: a few cerulean motes along the beam while it holds something. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, VortexAttenuatorBlockEntity be) {
        if (be.beamLength <= 0 || !state.getValue(VortexAttenuatorBlock.POWERED) || level.getGameTime() % 2 != 0) {
            return;
        }
        Direction dir = state.getValue(VortexAttenuatorBlock.FACING);
        for (int i = 0; i < 3; i++) {
            double t = 0.6 + level.random.nextDouble() * (be.beamLength - 0.6);
            level.addParticle(BEAM, pos.getX() + 0.5 + dir.getStepX() * t + (level.random.nextDouble() - 0.5) * 0.15,
                    pos.getY() + 0.5 + dir.getStepY() * t + (level.random.nextDouble() - 0.5) * 0.15,
                    pos.getZ() + 0.5 + dir.getStepZ() * t + (level.random.nextDouble() - 0.5) * 0.15, 0.0, 0.0, 0.0);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.target != null) {
            tag.putLong("Target", this.target.asLong());
            tag.putBoolean("TargetIsRift", this.targetIsRift);
        }
        if (this.heldOriginal != null) {
            tag.putInt("HeldType", this.heldOriginal.ordinal());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.target = tag.contains("Target") ? BlockPos.of(tag.getLong("Target")) : null;
        this.targetIsRift = tag.getBoolean("TargetIsRift");
        this.heldOriginal = tag.contains("HeldType") ? NodeType.values()[tag.getInt("HeldType")] : null;
        this.dirty = true;
        this.registered = false;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("BeamLength", this.target == null ? 0 : this.beamLength);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        this.beamLength = tag.getInt("BeamLength");
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
