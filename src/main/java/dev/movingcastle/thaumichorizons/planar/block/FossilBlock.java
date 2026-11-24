package dev.movingcastle.thaumichorizons.planar.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The Primordial Fossil (original {@code blockLeviathan}): rock that breathes smoke from a random exposed face (client {@code animateTick}); no other behaviour. */
public final class FossilBlock extends Block {
    public static final MapCodec<FossilBlock> CODEC = simpleCodec(FossilBlock::new);

    public FossilBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction face = Direction.getRandom(random);
        BlockPos next = pos.relative(face);
        if (level.getBlockState(next).isSolidRender(level, next)) {
            return;
        }
        double x = pos.getX() + 0.5 + face.getStepX() * 0.55 + (face.getStepX() == 0 ? random.nextDouble() - 0.5 : 0.0);
        double y = pos.getY() + 0.5 + face.getStepY() * 0.55 + (face.getStepY() == 0 ? random.nextDouble() - 0.5 : 0.0);
        double z = pos.getZ() + 0.5 + face.getStepZ() * 0.55 + (face.getStepZ() == 0 ? random.nextDouble() - 0.5 : 0.0);
        level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.02, 0.0);
    }
}
