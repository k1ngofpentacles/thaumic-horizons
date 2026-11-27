package dev.movingcastle.thaumichorizons.planar.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * The Balanced Crystal Cluster (original TC4 {@code blockCrystal} meta 6, the "mixed" cluster): a crystal cluster attached to the face
 * it was placed on (the host's clusters need a sturdy face behind them; this is a vanilla cluster block with the same rule). Light 7.
 * Every so often a spark in one of the six primal colours drifts off it (TC4: one in 17 per animate tick, a random primal colour).
 * Client-side only and per animate tick: nothing runs on the server. Drops: one essentia crystal of each primal (loot table).
 */
public final class BalancedClusterBlock extends AmethystClusterBlock {
    /** The host's primal colours (aer, terra, ignis, aqua, ordo, perditio), as the host's crystal blocks are tinted. */
    private static final int[] PRIMAL_COLOURS = {0xFFFF7E, 0x56C000, 0xFF5A01, 0x3CD4FC, 0xD5CCEC, 0x404040};

    public BalancedClusterBlock(Properties properties) {
        super(7.0F, 3.0F, properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(17) != 0) {
            return;
        }
        int rgb = PRIMAL_COLOURS[random.nextInt(PRIMAL_COLOURS.length)];
        Vector3f colour = new Vector3f(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
        level.addParticle(new DustParticleOptions(colour, 0.8F), pos.getX() + 0.3 + random.nextFloat() * 0.4, pos.getY() + 0.3 + random.nextFloat() * 0.4,
                pos.getZ() + 0.3 + random.nextFloat() * 0.4, 0.0, 0.02, 0.0);
    }
}
