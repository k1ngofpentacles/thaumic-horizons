package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THMachines;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Original {@code BlockNodeMonitor}: fixed to a face of a block that holds a node ({@code FACING} points at the node), and a redstone
 * signal of 15 while any aspect of the node is at most 1 (a drained aspect counts, which the original missed).
 */
public final class NodeMonitorBlock extends BaseEntityBlock {
    public static final MapCodec<NodeMonitorBlock> CODEC = simpleCodec(NodeMonitorBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        SHAPES[Direction.DOWN.get3DDataValue()] = Block.box(0, 0, 0, 16, 4, 16);
        SHAPES[Direction.UP.get3DDataValue()] = Block.box(0, 12, 0, 16, 16, 16);
        SHAPES[Direction.NORTH.get3DDataValue()] = Block.box(0, 0, 0, 16, 16, 4);
        SHAPES[Direction.SOUTH.get3DDataValue()] = Block.box(0, 0, 12, 16, 16, 16);
        SHAPES[Direction.WEST.get3DDataValue()] = Block.box(0, 0, 0, 4, 16, 16);
        SHAPES[Direction.EAST.get3DDataValue()] = Block.box(12, 0, 0, 16, 16, 16);
    }

    public NodeMonitorBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.DOWN).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    private static boolean nodeAt(LevelReader level, BlockPos pos, Direction toward) {
        return level.getBlockEntity(pos.relative(toward)) instanceof BlockEntityNode;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return nodeAt(level, pos, state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction toward = context.getClickedFace().getOpposite();
        BlockState state = this.defaultBlockState().setValue(FACING, toward);
        return nodeAt(context.getLevel(), context.getClickedPos(), toward) ? state : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction == state.getValue(FACING) && !nodeAt(level, pos, direction) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(POWERED) ? 15 : 0;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NodeMonitorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, THMachines.NODE_MONITOR_BE.get(), NodeMonitorBlockEntity::serverTick);
    }
}
