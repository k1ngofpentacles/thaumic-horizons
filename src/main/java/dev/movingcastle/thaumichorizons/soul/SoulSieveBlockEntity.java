package dev.movingcastle.thaumichorizons.soul;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.VisRelayHelper;
import com.leclowndu93150.thaumaturge.content.essentia.jar.BlockEntityJarBrain;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * The Soul Sieve (original {@code TileSoulExtractor}). One soul sand is sieved over 1200 ticks into 1200 soul bits (one per tick,
 * plus the Aer centivis it drains) for whatever sits directly above: a Thaumaturge jar brain (1% of a bit becomes experience) or an
 * {@link ISoulReceiver}. The sand goes out below. Fixes: sand is taken only when a receiver is above (the original burned one),
 * sand that does not fit below is dropped (the original lost it), and the block is synced only when its running state changes.
 */
public final class SoulSieveBlockEntity extends SoulMachineBlockEntity {
    public static final int MAX_TICKS = 1200;
    /** Ticks between receiver checks while nothing is running. */
    private static final int IDLE_CHECK = 10;

    private int ticksLeft;
    private boolean extracting;
    private int idleTicks;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return index == 0 ? SoulSieveBlockEntity.this.ticksLeft : 0;
        }

        @Override
        public void set(int index, int value) {
            if (index == 0) {
                SoulSieveBlockEntity.this.ticksLeft = value;
            }
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public SoulSieveBlockEntity(BlockPos pos, BlockState state) {
        super(THBlocks.SOUL_SIEVE_BLOCK_ENTITY.get(), pos, state, 1);
    }

    public int ticksLeft() {
        return this.ticksLeft;
    }

    public boolean extracting() {
        return this.extracting;
    }

    /** Test and tooling hook: set the sieve's timer directly. */
    public void setTicksLeft(int ticks) {
        this.ticksLeft = ticks;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(Items.SOUL_SAND);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    // ---------------------------------------------------------------- receivers
    private static boolean accepts(@Nullable BlockEntity above) {
        if (above instanceof BlockEntityJarBrain brain) {
            return brain.xp() < BlockEntityJarBrain.XP_MAX;
        }
        return above instanceof ISoulReceiver r && r.canAcceptSouls();
    }

    private static void feed(Level level, BlockEntity above, int bits) {
        if (above instanceof BlockEntityJarBrain brain) {
            int gain = 0;
            for (int i = 0; i < bits; i++) {
                if (level.random.nextDouble() > 0.99) {
                    gain++;
                }
            }
            if (gain > 0) {
                brain.setXp(Math.min(BlockEntityJarBrain.XP_MAX, brain.xp() + gain));
            }
        } else if (above instanceof ISoulReceiver r) {
            r.addSoulBits(bits);
        }
    }

    // ---------------------------------------------------------------- ticking
    public static void serverTick(Level level, BlockPos pos, BlockState state, SoulSieveBlockEntity be) {
        boolean idle = be.ticksLeft <= 0 && !be.extracting;
        if (idle) {
            if (be.items.get(0).isEmpty() || ++be.idleTicks < IDLE_CHECK) {
                return;
            }
            be.idleTicks = 0;
        }
        boolean wasExtracting = be.extracting;
        boolean wasRunning = be.ticksLeft > 0;
        BlockEntity above = level.getBlockEntity(pos.above());
        boolean ok = accepts(above);
        if (be.ticksLeft <= 0) {
            if (!ok || be.items.get(0).isEmpty()) {
                be.extracting = false;
                be.finishTick(wasExtracting, wasRunning);
                return;
            }
            be.items.get(0).shrink(1);
            be.ticksLeft = MAX_TICKS;
            be.setChanged();
        }
        if (!ok) {
            be.extracting = false;
            be.finishTick(wasExtracting, wasRunning);
            return;
        }
        be.extracting = true;
        int boost = level instanceof ServerLevel sl ? VisRelayHelper.drainCentivis(sl, pos, TTAspects.AER, 10, false) : 0;
        int bits = 1 + boost;
        be.ticksLeft -= bits;
        feed(level, above, bits);
        if (be.ticksLeft <= 0) {
            be.ticksLeft = 0;
            be.outputSand(level, pos);
        }
        be.finishTick(wasExtracting, wasRunning);
    }

    private void finishTick(boolean wasExtracting, boolean wasRunning) {
        if (wasExtracting != this.extracting || wasRunning != this.ticksLeft > 0) {
            this.setChanged();
            this.sync();
        }
    }

    /** Client: the sieve shakes while it runs; every 360 ticks (18 s) it sounds and releases souls. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, SoulSieveBlockEntity be) {
        if (!be.extracting || be.ticksLeft <= 0 || level.getGameTime() % 360 != 0) {
            return;
        }
        level.playLocalSound(pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 1.0F, 0.5F, false);
        for (int i = 0; i < 10; i++) {
            level.addParticle(ParticleTypes.SOUL, pos.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.8, pos.getY() + 0.8,
                    pos.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.8, 0.0, level.random.nextDouble() * 0.05, 0.0);
        }
    }

    private void outputSand(Level level, BlockPos pos) {
        ItemStack sand = new ItemStack(Items.SAND);
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos.below(), Direction.UP);
        ItemStack rest = handler == null ? sand : ItemHandlerHelper.insertItemStacked(handler, sand, false);
        if (!rest.isEmpty()) {
            ItemEntity drop = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, rest);
            drop.setDeltaMovement(0.0, 0.0, 0.0);
            level.addFreshEntity(drop);
        }
    }

    // ---------------------------------------------------------------- saving
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("ticks", this.ticksLeft);
        tag.putBoolean("extracting", this.extracting);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.ticksLeft = tag.getInt("ticks");
        this.extracting = tag.getBoolean("extracting");
    }
}
