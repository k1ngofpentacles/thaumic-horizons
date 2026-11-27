package dev.movingcastle.thaumichorizons.lens;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Evanescent block (original {@code BlockEvanescent}): a clear stand-in that the Evanescent lens swaps, client side only, into the
 * cells it looks through; it never exists on a server and is never saved. It keeps the full outline and collision of the cell it hides so
 * the crosshair and the player's movement agree with the real world, lets light through, and answers digging with the progress of the
 * real block under it, so the block you look at can still be mined.
 */
public final class EvanescentBlock extends Block {
    /** Client only: the real block state of every cell currently swapped (by {@link BlockPos#asLong}). */
    public static final Long2ObjectOpenHashMap<BlockState> REAL = new Long2ObjectOpenHashMap<>();

    public EvanescentBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return adjacent.is(this);
    }

    /** As glass: a full collision cube would otherwise count as an occluder (0.2) and darken every face seen through it. */
    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState real = REAL.get(pos.asLong());
        return real == null ? 0.0F : real.getDestroyProgress(player, level, pos);
    }
}
