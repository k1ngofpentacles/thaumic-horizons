package dev.movingcastle.thaumichorizons.planar.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Metal and Wooden Spike and the Tooth (original {@code BlockSpike}): a cone mounted on any solid side, {@code FACING} being the way the tip points
 * (the original stored the face it was placed against). Contact deals cactus damage 1.0. The original's collision box was nearly the whole block (a
 * sixteenth cut off the tip side), kept here; the outline follows the cone.
 */
public final class SpikeBlock extends Block {
    public static final MapCodec<SpikeBlock> CODEC = simpleCodec(SpikeBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public SpikeBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The collision box (original BlockSpike:151-215): the whole block minus a sixteenth on the tip side. */
    public static VoxelShape slab(Direction tip) {
        return switch (tip) {
            case UP -> Block.box(0.0, 0.0, 0.0, 16.0, 15.0, 16.0);
            case DOWN -> Block.box(0.0, 1.0, 0.0, 16.0, 16.0, 16.0);
            case NORTH -> Block.box(0.0, 0.0, 1.0, 16.0, 16.0, 16.0);
            case SOUTH -> Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 15.0);
            case EAST -> Block.box(0.0, 0.0, 0.0, 15.0, 16.0, 16.0);
            case WEST -> Block.box(1.0, 0.0, 0.0, 16.0, 16.0, 16.0);
        };
    }

    /** The cone's outline: the full length along the tip axis, inset from the sides. */
    public static VoxelShape cone(Direction tip) {
        return switch (tip) {
            case UP -> Block.box(2.0, 0.0, 2.0, 14.0, 15.0, 14.0);
            case DOWN -> Block.box(2.0, 1.0, 2.0, 14.0, 16.0, 14.0);
            case NORTH -> Block.box(2.0, 2.0, 1.0, 14.0, 14.0, 16.0);
            case SOUTH -> Block.box(2.0, 2.0, 0.0, 14.0, 14.0, 15.0);
            case EAST -> Block.box(0.0, 2.0, 2.0, 15.0, 14.0, 14.0);
            case WEST -> Block.box(1.0, 2.0, 2.0, 16.0, 14.0, 14.0);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return cone(state.getValue(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return slab(state.getValue(FACING));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide()) {
            entity.hurt(level.damageSources().cactus(), 1.0F);
        }
    }

    /** True when the block behind a spike with this tip direction can carry it (any solid face, the original's {@code isSideSolid}). */
    public static boolean mounted(LevelReader level, BlockPos pos, Direction tip) {
        BlockPos behind = pos.relative(tip.getOpposite());
        return level.getBlockState(behind).isFaceSturdy(level, behind, tip);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mounted(level, pos, state.getValue(FACING));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        if (mounted(context.getLevel(), context.getClickedPos(), clicked)) {
            return this.defaultBlockState().setValue(FACING, clicked);
        }
        for (Direction d : Direction.values()) {
            if (mounted(context.getLevel(), context.getClickedPos(), d)) {
                return this.defaultBlockState().setValue(FACING, d);
            }
        }
        return null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return this.canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }
}
