package dev.movingcastle.thaumichorizons.vat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The glass ring of the vat (original {@code BlockVat}, meta 10). */
public class VatBlock extends Block {
    /** Which glass layer: the upper one (under the lid) or the lower one (over the base). Look only. */
    public static final BooleanProperty UPPER = BooleanProperty.create("upper");
    /** The compass side of the controller this cell stands on. Look only. */
    public static final EnumProperty<VatSlot> SLOT = EnumProperty.create("slot", VatSlot.class);

    public VatBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(UPPER, false).setValue(SLOT, VatSlot.CENTRE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(UPPER, SLOT);
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return adjacent.getBlock() instanceof VatBlock || adjacent.getBlock() instanceof VatInteriorBlock;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return VatStructure.activateWithItem(level, pos, player, hand, stack, false);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return VatStructure.activate(level, pos, player, false);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        VatStructure.partRemoved(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, moved);
    }
}
