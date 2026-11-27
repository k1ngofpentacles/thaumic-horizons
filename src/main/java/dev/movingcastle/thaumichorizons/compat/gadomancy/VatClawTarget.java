package dev.movingcastle.thaumichorizons.compat.gadomancy;

import dev.movingcastle.gadomancy.api.ClawTarget;
import dev.movingcastle.gadomancy.claw.InfusionClawEntity;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import dev.movingcastle.thaumichorizons.vat.VatBlockEntity;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Horizons vat's matrix as an Infusion Claw target (original Gadomancy {@code IntegrationThaumicHorizions}: a vis-costing click
 * behaviour on the vat matrix; working while the vat's mode is neither curative nor standing by; instability {@code ceil(x * 0.5)}).
 */
public final class VatClawTarget implements ClawTarget {
    @Override
    public boolean matches(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity) {
        return state.is(THInfusion.VAT_MATRIX.get()) && level.getBlockEntity(pos.below()) instanceof VatBlockEntity;
    }

    @Override
    public boolean costsVis() {
        return true;
    }

    @Override
    public boolean isWorking(Level level, BlockPos pos) {
        return level.getBlockEntity(pos.below()) instanceof VatBlockEntity vat
                && vat.mode() != VatBlockEntity.MODE_CURATIVE && vat.mode() != VatBlockEntity.MODE_STANDBY;
    }

    @Override
    public void addInstability(ServerLevel level, BlockPos pos, int amount) {
        if (level.getBlockEntity(pos.below()) instanceof VatBlockEntity vat) {
            vat.addRitualInstability((int) Math.ceil(amount * 0.5));
        }
    }

    @Override
    public boolean click(ServerLevel level, BlockPos pos, ItemStack wand, Player fake) {
        if (!(fake instanceof ServerPlayer sp) || !(level.getBlockEntity(pos.below()) instanceof VatBlockEntity vat)) {
            return false;
        }
        // Deviation (user, 2026-11-27): the claw's owner is the ritual's starter, so Instilled Loyalty binds to them; the original
        // used the fake player (a claw-made loyal creature obeyed nobody). The original would be fake.getUUID().
        UUID starter = level.getBlockEntity(pos.above()) instanceof InfusionClawEntity claw && claw.ownerId() != null
                ? claw.ownerId() : fake.getUUID();
        return vat.startInfusion(level, sp, starter);
    }
}
