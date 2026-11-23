package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import dev.movingcastle.thaumichorizons.registry.THMachines;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original {@code TileEssentiaDynamo}: takes essentia from below (a pipe pushes it, or it pulls from a releasing conduit under it), one
 * unit lasts {@link #TICKS_PER_UNIT} ticks, and while it lasts the dynamo offers {@link #TOTAL} cV per tick split over the primals of the
 * aspect (integer division, as the original: five primals give 2 each). No buffer. It supplies a relay network through the SOURCE capability.
 */
public final class EssentiaDynamoBlockEntity extends BlockEntity implements IEssentiaConduit {
    public static final int TICKS_PER_UNIT = 21;
    public static final int TOTAL = 12;
    private static final int SUCTION = 128;
    private static final Direction INTAKE = Direction.DOWN;

    private int ticksProvided;
    @Nullable
    private ResourceKey<IAspect> aspect;
    private final PrimalOutput output = new PrimalOutput();
    /** Client animation. */
    public float rise;
    public float rotation;
    public float rotation2;

    public EssentiaDynamoBlockEntity(BlockPos pos, BlockState state) {
        super(THMachines.ESSENTIA_DYNAMO_BE.get(), pos, state);
    }

    public PrimalOutput output() {
        return this.output;
    }

    public int ticksProvided() {
        return this.ticksProvided;
    }

    /** The primals an aspect reduces to (compounds recurse through their components). */
    public static Set<Holder<IAspect>> primalsOf(Holder<IAspect> aspect) {
        Set<Holder<IAspect>> out = new LinkedHashSet<>();
        collect(aspect, out, 0);
        return out;
    }

    private static void collect(Holder<IAspect> aspect, Set<Holder<IAspect>> out, int depth) {
        if (depth > 8) {
            return;
        }
        List<Holder<IAspect>> parts = aspect.value().components();
        if (parts.isEmpty()) {
            out.add(aspect);
        } else {
            for (Holder<IAspect> part : parts) {
                collect(part, out, depth + 1);
            }
        }
    }

    /** cV per tick per primal index (in {@link PrimalOutput#ORDER}) for an aspect: 12 / primal count. */
    public static int[] split(Level level, @Nullable ResourceKey<IAspect> key) {
        int[] out = new int[6];
        Holder<IAspect> held = key == null ? null : Aspects.resolve(level, key);
        if (held == null) {
            return out;
        }
        Set<Holder<IAspect>> primals = primalsOf(held);
        if (primals.isEmpty()) {
            return out;
        }
        int each = TOTAL / primals.size();
        for (Holder<IAspect> primal : primals) {
            int i = primal.unwrapKey().map(PrimalOutput::indexOf).orElse(-1);
            if (i >= 0) {
                out[i] = each;
            }
        }
        return out;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EssentiaDynamoBlockEntity be) {
        if (be.ticksProvided > 0) {
            be.ticksProvided--;
            be.refill(level);
            if (be.ticksProvided == 0) {
                java.util.Arrays.fill(be.output.budget, 0);
                be.aspect = null;
                be.changed(level);
            }
        } else if (level.getGameTime() % 5L == 0L) {
            be.drawFromBelow(level, pos);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, EssentiaDynamoBlockEntity be) {
        boolean on = be.ticksProvided > 0;
        float target = on ? 0.3F : 0.0F;
        be.rise += Math.max(-0.01F, Math.min(0.01F, target - be.rise));
        if (on || be.rise > 0.0F) {
            be.rotation += on ? 6.0F : 2.0F;
            be.rotation2 += on ? 4.0F : 1.0F;
        }
    }

    private void refill(Level level) {
        int[] split = split(level, this.aspect);
        System.arraycopy(split, 0, this.output.budget, 0, 6);
    }

    private void drawFromBelow(Level level, BlockPos pos) {
        Direction touching = INTAKE.getOpposite();
        IEssentiaConduit source = EssentiaFlowHandler.conduit(level, pos.relative(INTAKE), touching);
        if (source != null && source.connectsOn(touching) && source.releasesOn(touching)) {
            Holder<IAspect> offered = source.heldAspect(touching);
            if (offered != null && source.heldAmount(touching) >= 1 && source.pull(touching).strength() < SUCTION && SUCTION >= source.pullThreshold()
                    && source.extract(offered, 1, touching, false) == 1) {
                this.begin(level, offered);
            }
        }
    }

    private void begin(Level level, Holder<IAspect> held) {
        this.aspect = held.unwrapKey().orElse(null);
        this.ticksProvided += TICKS_PER_UNIT;
        this.refill(level);
        this.changed(level);
    }

    private void changed(Level level) {
        this.setChanged();
        level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
    }

    // ---------------------------------------------------------------- essentia
    @Override
    public int insert(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        if (count >= 1 && side == INTAKE && this.ticksProvided <= 20 && this.level != null) {
            if (!simulate) {
                this.begin(this.level, type);
            }
            return 1;
        }
        return 0;
    }

    @Override
    public int roomFor(Holder<IAspect> aspect, Direction side) {
        return side == INTAKE && this.ticksProvided <= 20 ? 1 : 0;
    }

    @Override
    public int extract(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        return 0;
    }

    @Nullable
    @Override
    public Holder<IAspect> heldAspect(@Nullable Direction side) {
        return null;
    }

    @Override
    public int heldAmount(@Nullable Direction side) {
        return 0;
    }

    @Override
    public EssentiaPull pull(@Nullable Direction side) {
        return side == INTAKE && this.ticksProvided <= 20 ? EssentiaPull.any(SUCTION) : EssentiaPull.NONE;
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
        return side == INTAKE;
    }

    @Override
    public boolean connectsOn(Direction side) {
        return side == INTAKE;
    }

    // ---------------------------------------------------------------- save
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Ticks", this.ticksProvided);
        if (this.aspect != null) {
            tag.putString("Aspect", this.aspect.location().toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.ticksProvided = tag.getInt("Ticks");
        this.aspect = tag.contains("Aspect") ? ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(tag.getString("Aspect"))) : null;
        if (this.level != null && !this.level.isClientSide() && this.ticksProvided > 0) {
            this.refill(this.level);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
