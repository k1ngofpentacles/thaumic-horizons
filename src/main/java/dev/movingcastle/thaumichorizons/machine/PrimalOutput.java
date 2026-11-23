package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.IVisRelaySource;
import com.leclowndu93150.thaumaturge.api.transaction.SnapshotJournal;
import com.leclowndu93150.thaumaturge.api.transaction.TransactionContext;
import java.util.List;
import net.minecraft.resources.ResourceKey;

/**
 * The centivis a dynamo offers a Vis Relay network: a per-tick budget for each primal, refilled by the owner every tick (the original
 * refilled {@code primalsActuallyProvided} every tick, so nothing is banked). The budget is index-aligned with {@link #ORDER}.
 * Drains are rollback-safe through a snapshot journal.
 */
public final class PrimalOutput implements IVisRelaySource {
    /** The six primals in the original's order (also the Vis Dynamo's toggle order, button ids 1-6). */
    public static final List<ResourceKey<IAspect>> ORDER = List.of(TTAspects.AER, TTAspects.TERRA, TTAspects.IGNIS, TTAspects.AQUA,
            TTAspects.ORDO, TTAspects.PERDITIO);

    public final int[] budget = new int[6];
    private final Journal journal = new Journal();

    public static int indexOf(ResourceKey<IAspect> key) {
        return ORDER.indexOf(key);
    }

    /**
     * Always true: a Vis Relay links only to a source that can supply at the moment it scans (every 40 ticks), and a dynamo is idle most of
     * the time. The budget is 0 while idle, so a drain simply returns nothing.
     */
    @Override
    public boolean canSupply() {
        return true;
    }

    @Override
    public int availableCentivis(ResourceKey<IAspect> aspect) {
        int i = indexOf(aspect);
        return i < 0 ? 0 : this.budget[i];
    }

    @Override
    public int drainCentivis(ResourceKey<IAspect> aspect, int amount, TransactionContext transaction) {
        int i = indexOf(aspect);
        if (i < 0 || amount <= 0) {
            return 0;
        }
        int taken = Math.min(amount, this.budget[i]);
        if (taken > 0) {
            this.journal.updateSnapshots(transaction);
            this.budget[i] -= taken;
        }
        return taken;
    }

    private final class Journal extends SnapshotJournal<int[]> {
        @Override
        protected int[] createSnapshot() {
            return PrimalOutput.this.budget.clone();
        }

        @Override
        protected void revertToSnapshot(int[] snapshot) {
            System.arraycopy(snapshot, 0, PrimalOutput.this.budget, 0, snapshot.length);
        }
    }
}
