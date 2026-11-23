package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.thaumichorizons.registry.THMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original {@code TileVisDynamo}. A player holding right mouse with an unfocused wand aimed at it pays {@link #DRAW} cV per enabled
 * primal every {@link #INTERVAL} ticks (through the wand's own discounts); each payment keeps that primal supplying for
 * {@link #LINGER} ticks at {@link #RATE} cV per tick to the Vis Relay network (the SOURCE capability). It ticks only while active.
 */
public final class VisDynamoBlockEntity extends BlockEntity {
    public static final int DRAW = 40;
    public static final int INTERVAL = 5;
    public static final int RATE = 5;
    public static final int LINGER = 10;

    /** Menu button ids 1-6 = {@link PrimalOutput#ORDER} index + 1. */
    private final boolean[] enabled = {true, true, true, true, true, true};
    private final long[] until = new long[6];
    private boolean active;
    private final PrimalOutput output = new PrimalOutput();
    /** Client animation: ring rise 0..0.3 and the two spin angles. */
    public float rise;
    public float rotation;
    public float rotation2;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return VisDynamoBlockEntity.this.enabled[index] ? 1 : 0;
        }

        @Override
        public void set(int index, int value) {
            VisDynamoBlockEntity.this.enabled[index] = value != 0;
        }

        @Override
        public int getCount() {
            return 6;
        }
    };

    public VisDynamoBlockEntity(BlockPos pos, BlockState state) {
        super(THMachines.VIS_DYNAMO_BE.get(), pos, state);
    }

    public PrimalOutput output() {
        return this.output;
    }

    public boolean isActive() {
        return this.active;
    }

    public boolean isEnabled(int index) {
        return this.enabled[index];
    }

    public void toggle(int index) {
        if (index >= 0 && index < 6) {
            this.enabled[index] = !this.enabled[index];
            this.setChanged();
        }
    }

    /** One hold tick (the caller calls it every {@link #INTERVAL} ticks). Returns whether any primal was paid. */
    public boolean hold(ServerLevel level, Player player, ItemStack wand) {
        boolean any = false;
        long now = level.getGameTime();
        for (int i = 0; i < 6; i++) {
            if (this.enabled[i] && WandVisHelper.drainOne(wand, player, PrimalOutput.ORDER.get(i), DRAW, false)) {
                this.until[i] = now + LINGER;
                any = true;
            }
        }
        if (any && !this.active) {
            this.active = true;
            this.refill(now);
            this.sync();
        }
        return any;
    }

    private void refill(long now) {
        for (int i = 0; i < 6; i++) {
            this.output.budget[i] = this.enabled[i] && now < this.until[i] ? RATE : 0;
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VisDynamoBlockEntity be) {
        if (!be.active) {
            return;
        }
        long now = level.getGameTime();
        be.refill(now);
        boolean any = false;
        for (int b : be.output.budget) {
            any |= b > 0;
        }
        if (!any) {
            be.active = false;
            be.sync();
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, VisDynamoBlockEntity be) {
        float target = be.active ? 0.3F : 0.0F;
        be.rise += Math.max(-0.01F, Math.min(0.01F, target - be.rise));
        if (be.active || be.rise > 0.0F) {
            be.rotation += be.active ? 6.0F : 2.0F;
            be.rotation2 += be.active ? 4.0F : 1.0F;
        }
        if (be.active && level.random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5,
                    pos.getY() + 0.9, pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.5, 0.0, 0.02, 0.0);
        }
    }

    private void sync() {
        this.setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        int bits = 0;
        for (int i = 0; i < 6; i++) {
            if (this.enabled[i]) {
                bits |= 1 << i;
            }
        }
        tag.putInt("Enabled", bits);
        tag.putBoolean("Active", this.active);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int bits = tag.contains("Enabled") ? tag.getInt("Enabled") : 63;
        for (int i = 0; i < 6; i++) {
            this.enabled[i] = (bits & (1 << i)) != 0;
        }
        // an active dynamo does not survive a reload: the hold that kept it running is gone
        this.active = this.level != null && this.level.isClientSide() && tag.getBoolean("Active");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = this.saveWithoutMetadata(registries);
        tag.putBoolean("Active", this.active);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** The primal a toggle button controls. */
    public static ResourceKey<IAspect> primal(int index) {
        return PrimalOutput.ORDER.get(index);
    }
}
