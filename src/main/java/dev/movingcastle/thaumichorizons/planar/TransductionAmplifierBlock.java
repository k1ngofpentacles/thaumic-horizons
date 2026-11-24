package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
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
 * Transduction Amplifier (original {@code BlockTransductionAmplifier}): fixed to a face of an <b>energized</b> node ({@code FACING} points
 * at it); a redstone signal makes it add 10 base vis per aspect to that node. The block goes when the node does.
 */
public final class TransductionAmplifierBlock extends BaseEntityBlock {
    public static final MapCodec<TransductionAmplifierBlock> CODEC = simpleCodec(TransductionAmplifierBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        SHAPES[Direction.DOWN.get3DDataValue()] = Block.box(2, 0, 2, 14, 10, 14);
        SHAPES[Direction.UP.get3DDataValue()] = Block.box(2, 6, 2, 14, 16, 14);
        SHAPES[Direction.NORTH.get3DDataValue()] = Block.box(2, 2, 0, 14, 14, 10);
        SHAPES[Direction.SOUTH.get3DDataValue()] = Block.box(2, 2, 6, 14, 14, 16);
        SHAPES[Direction.WEST.get3DDataValue()] = Block.box(0, 2, 2, 10, 14, 14);
        SHAPES[Direction.EAST.get3DDataValue()] = Block.box(6, 2, 2, 16, 14, 14);
    }

    public TransductionAmplifierBlock(Properties properties) {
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
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    /** True when the block at {@code pos + toward} holds an energized node. */
    public static boolean energizedNodeAt(BlockGetter level, BlockPos pos, Direction toward) {
        return level.getBlockEntity(pos.relative(toward)) instanceof BlockEntityNode node && node.isEnergized();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return energizedNodeAt(level, pos, state.getValue(FACING));
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction toward = context.getClickedFace().getOpposite();
        if (!energizedNodeAt(level, pos, toward)) {
            toward = null;
            for (Direction d : context.getNearestLookingDirections()) {
                if (energizedNodeAt(level, pos, d)) {
                    toward = d;
                    break;
                }
            }
        }
        return toward == null ? null : this.defaultBlockState().setValue(FACING, toward).setValue(POWERED, level.hasNeighborSignal(pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        // the node becoming the rift does not remove the amplifier: the rift eats it with the rest of the cube (the original)
        boolean toRift = neighbour.is(THPlanar.PLANAR_VORTEX.get()) || neighbour.is(THPlanar.PLANAR_VORTEX_CREATIVE.get());
        return direction == state.getValue(FACING) && !toRift && !energizedNodeAt(level, pos, direction) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    /** A freshly placed amplifier that already has a signal starts a tick later (the block entity does not exist yet during the placement hook). */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        super.onPlace(state, level, pos, oldState, moving);
        if (!level.isClientSide() && !oldState.is(this) && state.getValue(POWERED)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        if (level.getBlockEntity(pos) instanceof TransductionAmplifierBlockEntity be) {
            be.refresh();
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (level.isClientSide()) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        }
        if (level.getBlockEntity(pos) instanceof TransductionAmplifierBlockEntity be) {
            be.refresh();
        }
    }

    /** A broken amplifier takes its 10 vis back off the node. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof TransductionAmplifierBlockEntity be) {
            be.deactivate();
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TransductionAmplifierBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, THPlanar.AMPLIFIER_BE.get(), TransductionAmplifierBlockEntity::serverTick);
    }
}
