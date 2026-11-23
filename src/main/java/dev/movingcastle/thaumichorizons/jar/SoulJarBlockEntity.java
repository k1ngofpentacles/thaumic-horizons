package dev.movingcastle.thaumichorizons.jar;

import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A placed critter jar. Holds the creature as the {@link THDataComponents#CRITTER} component (an implicit component: the item it
 * drops and the item that placed it carry the same data). No ticker: the client builds the creature to draw lazily, the server does nothing.
 */
public final class SoulJarBlockEntity extends BlockEntity {
    @Nullable
    private CustomData critter;
    @Nullable
    private Entity clientEntity;

    public SoulJarBlockEntity(BlockPos pos, BlockState state) {
        super(THBlocks.SOUL_JAR_BLOCK_ENTITY.get(), pos, state);
    }

    /** The held creature's data, or null for an empty jar. */
    @Nullable
    public CompoundTag creature() {
        return this.critter == null ? null : this.critter.copyTag();
    }

    public boolean isSoul() {
        return this.critter != null && this.critter.copyTag().getBoolean(Jars.SOUL);
    }

    public void setCritter(@Nullable CustomData critter) {
        this.critter = critter;
        this.clientEntity = null;
        this.setChanged();
    }

    /** Client: the creature to draw, built once from the data (never ticked). Null for a soul or empty jar or bad data. */
    @Nullable
    public Entity clientEntity() {
        if (this.clientEntity == null && this.critter != null && this.level != null) {
            CompoundTag tag = this.critter.copyTag();
            this.clientEntity = Jars.create(tag, this.level).orElse(null);
            if (this.clientEntity != null) {
                this.clientEntity.noPhysics = true;
                this.clientEntity.setYRot(0.0F);
                this.clientEntity.setXRot(0.0F);
                this.clientEntity.yRotO = 0.0F;
                this.clientEntity.xRotO = 0.0F;
                if (this.clientEntity instanceof net.minecraft.world.entity.LivingEntity living) {
                    living.yBodyRot = 0.0F;
                    living.yBodyRotO = 0.0F;
                    living.yHeadRot = 0.0F;
                    living.yHeadRotO = 0.0F;
                }
            }
        }
        return this.clientEntity;
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        this.critter = input.get(THDataComponents.CRITTER.get());
        this.clientEntity = null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (this.critter != null) {
            builder.set(THDataComponents.CRITTER.get(), this.critter);
        }
    }

    /** Implicit components are not saved with the block entity (only unused ones are), so the creature is written under its own key. */
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (this.critter != null) {
            tag.put("critter", this.critter.copyTag());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.critter = tag.contains("critter", 10) ? CustomData.of(tag.getCompound("critter")) : null;
        this.clientEntity = null;
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("critter");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
