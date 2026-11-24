package dev.movingcastle.thaumichorizons.planar.gate;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.core.Direction;

/** One of the 15 frame cells of an open gateway (original {@code BlockGatewayPortal}): hardness 2.5, no drops; breaking one closes the portal. */
public final class GatewayBlock extends Block {
    public static final MapCodec<GatewayBlock> CODEC = simpleCodec(GatewayBlock::new);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 14);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    public GatewayBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PART, 0).setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, AXIS);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            BlockPos rp = GatewayFrame.receptacleOf(pos, state.getValue(PART), state.getValue(AXIS));
            if (server.getBlockEntity(rp) instanceof ReceptacleBlockEntity be && be.open) {
                Gateways.close(server, rp, be);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
