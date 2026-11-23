package dev.movingcastle.thaumichorizons.soul;

import dev.movingcastle.thaumichorizons.registry.THBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The Soul Beacon (original {@code TileSoulBeacon}): holds no state; it exists to be drawn (with its beam) and found. */
public final class SoulBeaconBlockEntity extends BlockEntity {
    /** Client: game time when this beacon was first drawn, for the beam fade-in. */
    public long firstSeen = -1L;

    public SoulBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(THBlocks.SOUL_BEACON_BLOCK_ENTITY.get(), pos, state);
    }
}
