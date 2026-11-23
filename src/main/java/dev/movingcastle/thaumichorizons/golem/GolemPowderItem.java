package dev.movingcastle.thaumichorizons.golem;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Golem Animation Powder (original {@code ItemGolemPowder}): right-click a solid block to turn it into a golem for 60 seconds. The
 * original never used the powder up (it never decremented the stack); one powder is consumed per golem here (bug fix).
 */
public final class GolemPowderItem extends Item {
    public GolemPowderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel server)) {
            return GolemMaterials.valid(level, pos, level.getBlockState(pos)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        PowderGolems.Result result = PowderGolems.animate(server, pos, player, PowderGolems.POWDER_TICKS, false, false);
        if (result != PowderGolems.Result.OK) {
            return InteractionResult.FAIL;
        }
        if (!player.hasInfiniteMaterials()) {
            context.getItemInHand().shrink(1);
        }
        player.swing(context.getHand(), true);
        return InteractionResult.CONSUME;
    }
}
