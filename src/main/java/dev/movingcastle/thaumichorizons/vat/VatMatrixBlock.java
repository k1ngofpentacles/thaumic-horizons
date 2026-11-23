package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.casters.IInteractWithCaster;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The Modified Runic Matrix (original {@code BlockVatMatrix}): sits on a formed vat's controller and starts the creature
 * infusion when struck with a wand. Drawn by its block entity renderer only. Removing it while a ritual runs kills the subject.
 */
public class VatMatrixBlock extends BaseEntityBlock implements IInteractWithCaster {
    public static final MapCodec<VatMatrixBlock> CODEC = simpleCodec(VatMatrixBlock::new);
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 12.0, 13.0);

    public VatMatrixBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    /** Whether {@code pos} is directly above a vat controller. */
    public static boolean onController(LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(dev.movingcastle.thaumichorizons.registry.THVat.VAT_SOLID.get())
                && below.getValue(VatSolidBlock.ROLE) == VatRole.CONTROLLER;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return onController(level, pos);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return onController(context.getLevel(), context.getClickedPos()) ? defaultBlockState() : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos,
                                     BlockPos neighbourPos) {
        return !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VatMatrixBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, THInfusion.MATRIX_ENTITY.get(), VatMatrixBlockEntity::clientTick) : null;
    }

    /** The wand strikes the matrix: start the creature infusion of the vat below (original {@code TileVatMatrix.onWandRightClick}). */
    @Override
    public boolean onCasterRightClick(Level level, ItemStack stack, Player player, BlockPos pos, Direction face, InteractionHand hand) {
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp
                && server.getBlockEntity(pos.below()) instanceof VatBlockEntity vat) {
            vat.startInfusion(server, sp);
        }
        return true;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!level.isClientSide() && !state.is(newState.getBlock()) && level instanceof ServerLevel server
                && server.getBlockEntity(pos.below()) instanceof VatBlockEntity vat) {
            vat.matrixRemoved(server);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
