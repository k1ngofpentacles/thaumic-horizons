package dev.movingcastle.thaumichorizons.soul;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What a Soul Beacon needs from the block under it: an incarnation vat standing by with a revived corpse effigy (original vat mode 4).
 * The vat's block entity implements this (vat cycle, after the lanes merge; the H4 self-infusion handoff is {@link #receive}); until
 * then a finder can supply one. A beacon without a ready pad does nothing and the death goes ahead.
 */
public interface SoulPad {
    /** A revived effigy is standing by. */
    boolean ready();

    /** Where the reincarnated player appears. */
    Vec3 landing();

    /** The player takes the body: the vat returns to idle with the player as occupant, and any stored infusions apply. */
    void receive(ServerPlayer player);

    /** Extra lookups besides the block entity itself (used by tests and by the vat if it is not a single block entity). */
    List<Finder> FINDERS = new CopyOnWriteArrayList<>();

    interface Finder {
        @Nullable
        SoulPad find(ServerLevel level, BlockPos below);
    }

    @Nullable
    static SoulPad at(ServerLevel level, BlockPos below) {
        BlockEntity be = level.getBlockEntity(below);
        if (be instanceof SoulPad pad) {
            return pad;
        }
        for (Finder finder : FINDERS) {
            SoulPad pad = finder.find(level, below);
            if (pad != null) {
                return pad;
            }
        }
        return null;
    }
}
