package dev.movingcastle.thaumichorizons.planar.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A planar Crystal or the Deep Crystal: a translucent cube that hides its faces against its own kind (as glass does). */
public final class CrystalBlock extends Block {
    public static final MapCodec<CrystalBlock> CODEC = simpleCodec(CrystalBlock::new);

    public CrystalBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return adjacent.is(this) || super.skipRendering(state, adjacent, direction);
    }
}
