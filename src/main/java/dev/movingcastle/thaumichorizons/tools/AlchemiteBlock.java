package dev.movingcastle.thaumichorizons.tools;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Alchemite (original {@code BlockAlchemite extends BlockTNT}). Everything TNT does is inherited (flint and steel, fire charges,
 * redstone, burning arrows, fire spread); only what the fuse lights is the {@link PrimedAlchemite}, whose blast turns blocks and
 * victims into crystallised essentia. Destroyed by another explosion it chains with a short fuse, as TNT does.
 */
public class AlchemiteBlock extends TntBlock {
    public static final MapCodec<AlchemiteBlock> CODEC = simpleCodec(AlchemiteBlock::new);

    public AlchemiteBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public MapCodec<TntBlock> codec() {
        return (MapCodec) CODEC;
    }

    @Override
    public void onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction face, @Nullable LivingEntity igniter) {
        if (!level.isClientSide()) {
            PrimedAlchemite primed = new PrimedAlchemite(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, igniter);
            level.addFreshEntity(primed);
            level.playSound(null, primed.getX(), primed.getY(), primed.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
            level.gameEvent(igniter, GameEvent.PRIME_FUSE, pos);
        }
    }

    /** Chain reaction: a destroyed alchemite block lights with a fuse of {@code rand(fuse / 4) + fuse / 8} ticks (10 to 29). */
    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (!level.isClientSide()) {
            PrimedAlchemite primed = new PrimedAlchemite(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, explosion.getIndirectSourceEntity());
            int fuse = primed.getFuse();
            primed.setFuse((short) (level.random.nextInt(fuse / 4) + fuse / 8));
            level.addFreshEntity(primed);
        }
    }
}
