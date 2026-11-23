package dev.movingcastle.thaumichorizons.vat;

import dev.movingcastle.thaumichorizons.registry.THInfusion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Holds nothing: the matrix's state (instability, craft count, mode) lives in the vat controller below it. This only exists so
 * the matrix can be drawn by a block entity renderer and carries the client animation counters (original {@code TileVatMatrix}).
 */
public class VatMatrixBlockEntity extends BlockEntity {
    /** Eases 0 to 1 while a ritual runs, back to 0 after (original {@code startUp}). */
    public float startUp;
    public int ticks;

    public VatMatrixBlockEntity(BlockPos pos, BlockState state) {
        super(THInfusion.MATRIX_ENTITY.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, VatMatrixBlockEntity be) {
        be.ticks++;
        boolean running = level.getBlockEntity(pos.below()) instanceof VatBlockEntity vat && vat.mode() == VatBlockEntity.MODE_INFUSION;
        if (running) {
            if (be.startUp < 1.0F) {
                be.startUp = Math.min(1.0F, be.startUp + Math.max(be.startUp / 10.0F, 0.001F));
            }
        } else if (be.startUp > 0.0F) {
            be.startUp = Math.max(0.0F, be.startUp - 0.02F);
        }
    }
}
