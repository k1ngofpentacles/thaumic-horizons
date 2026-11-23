package dev.movingcastle.thaumichorizons.tools.focus;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.registry.THTools;
import dev.movingcastle.thaumichorizons.tools.LightOrbBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Illumination focus's rules (original {@code ItemFocusIllumination}). One cast on a block puts a light orb (level 14, permanent
 * until struck) in the empty cell beside the face that was hit; the solar upgrade makes it burn undead on contact. The orb's dye
 * colour is the focus's colour setting. Cost 1.00 aer and 1.00 ignis, paid from the hotbar wands on top of the spell's own cost. Where
 * the original placed anywhere, the port also respects block protection (the cell must be one the caster may build in).
 */
public final class Illumination {
    /** Centivis of aer and of ignis per orb (original 1.00 each). */
    public static final int COST = 100;

    private Illumination() {
    }

    public enum Result { PLACED, OCCUPIED, PROTECTED, NO_VIS }

    /** Places an orb in the cell next to {@code hit} on {@code face}. */
    public static Result place(ServerPlayer player, ServerLevel level, BlockPos hit, Direction face, int colour, boolean solar) {
        BlockPos cell = hit.relative(face);
        if (!level.getBlockState(cell).isAir()) {
            return Result.OCCUPIED;
        }
        if (!level.mayInteract(player, cell)) {
            return Result.PROTECTED;
        }
        if (!FocusSupport.pay(player, FocusSupport.cost(COST, 0, 0, COST))) {
            return Result.NO_VIS;
        }
        BlockState orb = (solar ? THTools.LIGHT_ORB_SOLAR : THTools.LIGHT_ORB).get().defaultBlockState()
                .setValue(LightOrbBlock.COLOUR, Math.max(0, Math.min(15, colour)));
        level.setBlock(cell, orb, 3);
        level.playSound(null, cell.getX() + 0.5, cell.getY() + 0.5, cell.getZ() + 0.5, TTSounds.WAND.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        return Result.PLACED;
    }
}
