package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import dev.movingcastle.thaumichorizons.registry.THVat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * One of the four essentia inlets (original {@code TileVatConnector}, the bottom edge centres). A pass-through to the
 * controller: pipes push into it (it pulls 128 while the vat wants essentia, pattern of the Thaumaturge Centrifuge), and
 * the controller also draws from conduits touching it. Also exposes the vat's reagent slots, insert only.
 */
public class VatInletBlockEntity extends BlockEntity implements IEssentiaConduit {
    private static final int PULL = 128;
    @Nullable
    private BlockPos controllerPos;

    public VatInletBlockEntity(BlockPos pos, BlockState state) {
        super(THVat.INLET.get(), pos, state);
    }

    @Nullable
    private VatBlockEntity controller() {
        if (level == null) {
            return null;
        }
        if (controllerPos != null && level.getBlockEntity(controllerPos) instanceof VatBlockEntity be) {
            return be;
        }
        controllerPos = VatStructure.findController(level, worldPosition);
        return controllerPos != null && level.getBlockEntity(controllerPos) instanceof VatBlockEntity be ? be : null;
    }

    public IItemHandler items() {
        VatBlockEntity c = controller();
        return c == null ? null : c.items();
    }

    /** Draw one unit from each conduit touching this inlet that holds something the vat wants; returns the units drawn. */
    int drawFromNeighbours(ServerLevel server, VatBlockEntity vat) {
        int drawn = 0;
        for (Direction d : Direction.values()) {
            Direction touching = d.getOpposite();
            IEssentiaConduit source = EssentiaFlowHandler.conduit(server, worldPosition.relative(d), touching);
            if (source == null || !source.connectsOn(touching) || !source.releasesOn(touching)) {
                continue;
            }
            Holder<IAspect> offered = source.heldAspect(touching);
            if (offered == null || source.heldAmount(touching) < 1 || offered.unwrapKey().isEmpty()) {
                continue;
            }
            ResourceKey<IAspect> key = offered.unwrapKey().get();
            if (vat.roomFor(key) <= 0 || source.pull(touching).strength() >= PULL || PULL < source.pullThreshold()) {
                continue;
            }
            if (source.extract(offered, 1, touching, false) == 1) {
                vat.accept(key, 1, false);
                drawn++;
            }
        }
        return drawn;
    }

    // ------------------------------------------------------------------ IEssentiaConduit

    @Override
    public int insert(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        VatBlockEntity c = controller();
        return c == null || type.unwrapKey().isEmpty() ? 0 : c.accept(type.unwrapKey().get(), count, simulate);
    }

    @Override
    public int roomFor(Holder<IAspect> type, Direction side) {
        VatBlockEntity c = controller();
        return c == null || type.unwrapKey().isEmpty() ? 0 : c.roomFor(type.unwrapKey().get());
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
        VatBlockEntity c = controller();
        return c != null && c.wantsEssentia() ? EssentiaPull.any(PULL) : EssentiaPull.NONE;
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
        return true;
    }

    @Override
    public boolean connectsOn(Direction side) {
        return true;
    }
}
