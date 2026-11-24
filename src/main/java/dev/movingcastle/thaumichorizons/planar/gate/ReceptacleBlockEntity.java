package dev.movingcastle.thaumichorizons.planar.gate;

import dev.movingcastle.thaumichorizons.registry.THPlanarGate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The receptacle's state (original {@code TileSlot}): the slotted keystone, whether its gateway is open, which of the plane's four slots, the alignment. No ticking. */
public final class ReceptacleBlockEntity extends BlockEntity {
    @Nullable
    public PlaneKey key;
    public boolean open;
    /** 1..4 (A..D) while open, else 0. */
    public int which;
    public boolean aligned;

    public ReceptacleBlockEntity(BlockPos pos, BlockState state) {
        super(THPlanarGate.RECEPTACLE_BE.get(), pos, state);
    }

    public void sync() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.key != null) {
            PlaneKey.CODEC.encodeStart(NbtOps.INSTANCE, this.key).result().ifPresent(t -> tag.put("Key", t));
        }
        tag.putBoolean("Open", this.open);
        tag.putInt("Which", this.which);
        tag.putBoolean("Aligned", this.aligned);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.key = tag.contains("Key") ? PlaneKey.CODEC.parse(NbtOps.INSTANCE, tag.get("Key")).result().orElse(null) : null;
        this.open = tag.getBoolean("Open");
        this.which = tag.getInt("Which");
        this.aligned = tag.getBoolean("Aligned");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
