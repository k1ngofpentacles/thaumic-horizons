package dev.movingcastle.thaumichorizons.soul;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import dev.movingcastle.thaumichorizons.jar.Jars;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import dev.movingcastle.thaumichorizons.registry.THBlocks;

/**
 * The Soulforge (original {@code TileSoulforge}): over a sieve, it needs Cognitio essentia into its lid (from above only) and turns
 * 9600 soul bits into one soul, up to 16 held. Right-click with an empty warded jar gives a soul jar holding a random profession.
 * Essentia is kept in thousandths of a unit, one thousandth per soul bit. Fixes: essentia never goes below zero (bits beyond what it
 * holds are refused), souls stop at 16 inside a batch, activation runs on the server only, and NBT keeps the base data.
 */
public final class SoulforgeBlockEntity extends BlockEntity implements ISoulReceiver, IEssentiaConduit {
    public static final int PROGRESS_MAX = 9600;
    public static final int MAX_SOULS = 16;
    public static final int ESSENTIA_MAX = 4000;
    public static final int DRAW_BELOW = 3000;
    public static final int PER_UNIT = 1000;
    public static final int SUCTION = 128;
    /** Ticks the forge keeps showing sparks after the last bits. */
    public static final int FORGING_TICKS = 3;
    private static final int POLL = 8;

    private int progress;
    private int souls;
    private int essentia;
    private int forging;
    /** Client only: game time of the last spark spawned by the renderer. */
    public long lastFx;

    public SoulforgeBlockEntity(BlockPos pos, BlockState state) {
        super(THBlocks.SOULFORGE_BLOCK_ENTITY.get(), pos, state);
    }

    public int souls() {
        return this.souls;
    }

    public int progress() {
        return this.progress;
    }

    public int essentia() {
        return this.essentia;
    }

    public boolean forging() {
        return this.forging > 0;
    }

    /** Tests: load the lid with essentia (thousandths) and souls. */
    public void setState(int souls, int essentia) {
        this.souls = souls;
        this.essentia = essentia;
        this.setChanged();
    }

    // ---------------------------------------------------------------- soul bits
    @Override
    public boolean canAcceptSouls() {
        return this.essentia > 0 && this.souls < MAX_SOULS;
    }

    @Override
    public void addSoulBits(int bits) {
        if (!this.canAcceptSouls()) {
            return;
        }
        int use = Math.min(bits, this.essentia);
        this.progress += use;
        this.essentia -= use;
        int before = this.souls;
        while (this.progress >= PROGRESS_MAX && this.souls < MAX_SOULS) {
            this.progress -= PROGRESS_MAX;
            this.souls++;
        }
        if (this.souls >= MAX_SOULS && this.progress >= PROGRESS_MAX) {
            this.progress = PROGRESS_MAX - 1;
        }
        boolean wasForging = this.forging > 0;
        this.forging = FORGING_TICKS;
        this.setChanged();
        if (!wasForging || before != this.souls) {
            this.sync();
        }
    }

    private void sync() {
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    // ---------------------------------------------------------------- ticking
    public static void serverTick(Level level, BlockPos pos, BlockState state, SoulforgeBlockEntity be) {
        if (be.forging > 0) {
            be.forging--;
            if (be.forging == 0) {
                be.sync();
            }
        }
        if (be.essentia < DRAW_BELOW && level.getGameTime() % POLL == 0) {
            be.draw();
        }
    }

    /** Original: one Cognitio from the conduit above whenever the lid holds less than 3 units. */
    private void draw() {
        Holder<IAspect> mind = Aspects.resolve(this.level, TTAspects.COGNITIO);
        BlockPos above = this.worldPosition.above();
        IEssentiaConduit source = EssentiaFlowHandler.conduit(this.level, above, Direction.DOWN);
        if (source == null || !source.connectsOn(Direction.DOWN) || !source.releasesOn(Direction.DOWN)) {
            return;
        }
        Holder<IAspect> offered = source.heldAspect(Direction.DOWN);
        if (offered == null || !offered.equals(mind) || source.heldAmount(Direction.DOWN) < 1) {
            return;
        }
        if (source.pull(Direction.DOWN).strength() < SUCTION && SUCTION >= source.pullThreshold()
                && source.extract(offered, 1, Direction.DOWN, false) == 1) {
            this.essentia += PER_UNIT;
            this.setChanged();
        }
    }

    // ---------------------------------------------------------------- activation
    /** Right-click with an empty warded jar (server): takes one jar, gives a soul jar of a random profession. */
    public boolean activate(Player player, ItemStack held) {
        if (this.level == null || this.level.isClientSide() || this.souls <= 0 || !Jars.isEmptyJar(held)) {
            return false;
        }
        held.shrink(1);
        ItemStack soul = Souls.soulJar(Souls.randomProfession(this.level.random));
        if (!player.getInventory().add(soul)) {
            player.drop(soul, false);
        }
        this.souls--;
        this.setChanged();
        this.sync();
        return true;
    }

    // ---------------------------------------------------------------- essentia (IEssentiaConduit)
    @Override
    public int insert(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        if (count < 1 || side != Direction.UP || this.level == null || !type.equals(Aspects.resolve(this.level, TTAspects.COGNITIO))) {
            return 0;
        }
        int room = (ESSENTIA_MAX - this.essentia) / PER_UNIT;
        int taken = Math.min(count, room);
        if (taken > 0 && !simulate) {
            this.essentia += taken * PER_UNIT;
            this.setChanged();
        }
        return Math.max(0, taken);
    }

    @Override
    public int roomFor(Holder<IAspect> type, Direction side) {
        return this.insert(type, Integer.MAX_VALUE / 2, side, true);
    }

    @Override
    public int extract(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        return 0;
    }

    @Nullable
    @Override
    public Holder<IAspect> heldAspect(@Nullable Direction side) {
        return this.essentia > 0 && this.level != null ? Aspects.resolve(this.level, TTAspects.COGNITIO) : null;
    }

    @Override
    public int heldAmount(@Nullable Direction side) {
        return (this.essentia + PER_UNIT - 1) / PER_UNIT;
    }

    @Override
    public EssentiaPull pull(@Nullable Direction side) {
        if (side != Direction.UP || this.essentia >= DRAW_BELOW || this.level == null) {
            return EssentiaPull.NONE;
        }
        return EssentiaPull.of(Aspects.resolve(this.level, TTAspects.COGNITIO), SUCTION);
    }

    @Override
    public int pullThreshold() {
        return 0;
    }

    @Override
    public boolean releasesOn(Direction side) {
        return false;
    }

    @Override
    public boolean receivesOn(Direction side) {
        return side == Direction.UP;
    }

    @Override
    public boolean connectsOn(Direction side) {
        return side == Direction.UP;
    }

    // ---------------------------------------------------------------- saving
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("souls", this.souls);
        tag.putInt("progress", this.progress);
        tag.putInt("essentia", this.essentia);
        tag.putInt("forging", this.forging);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.souls = tag.getInt("souls");
        this.progress = tag.getInt("progress");
        this.essentia = tag.getInt("essentia");
        this.forging = tag.getInt("forging");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
