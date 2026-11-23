package dev.movingcastle.thaumichorizons.soul;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Inspiratron (original {@code TileInspiratron}): slot 0 takes paper, slot 1 holds the Knowledge Fragments it writes. Each soul bit
 * from the sieve below has a 3% chance to add one progress; at 100 the progress is spent on a fragment and a sheet of paper. It needs no
 * vis itself. Fix: the output never goes past one full stack, whatever the batch.
 */
public final class InspiratronBlockEntity extends SoulMachineBlockEntity implements ISoulReceiver {
    public static final int PROGRESS_MAX = 100;
    private static final double CHANCE = 0.03;

    private int progress;
    /** Client only: smoothed yaw of the brain turning toward a watcher, and when it was last advanced. */
    public float rota;
    public long lastRender;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return InspiratronBlockEntity.this.progress;
        }

        @Override
        public void set(int index, int value) {
            InspiratronBlockEntity.this.progress = value;
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public InspiratronBlockEntity(BlockPos pos, BlockState state) {
        super(THBlocks.INSPIRATRON_BLOCK_ENTITY.get(), pos, state, 2);
    }

    public int progress() {
        return this.progress;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && stack.is(Items.PAPER);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == 1;
    }

    @Override
    public boolean canAcceptSouls() {
        ItemStack out = this.items.get(1);
        return !this.items.get(0).isEmpty() && (out.isEmpty() || out.getCount() < out.getMaxStackSize());
    }

    @Override
    public void addSoulBits(int bits) {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        boolean wrote = false;
        for (int i = 0; i < bits; i++) {
            if (!this.canAcceptSouls()) {
                break;
            }
            if (this.level.random.nextDouble() >= 1.0 - CHANCE) {
                this.progress++;
                wrote = true;
                if (this.progress >= PROGRESS_MAX) {
                    this.progress -= PROGRESS_MAX;
                    ItemStack out = this.items.get(1);
                    if (out.isEmpty()) {
                        this.items.set(1, new ItemStack(THItems.KNOWLEDGE_FRAGMENT.get()));
                    } else {
                        out.grow(1);
                    }
                    this.items.get(0).shrink(1);
                }
            }
        }
        if (wrote) {
            this.level.playSound(null, this.worldPosition, TTSounds.WRITE.get(), SoundSource.BLOCKS, 0.2F, this.level.random.nextFloat());
            this.setChanged();
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("progress", this.progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.progress = tag.getInt("progress");
    }
}
