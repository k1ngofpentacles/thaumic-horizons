package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import dev.movingcastle.thaumichorizons.registry.THMachines;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Original {@code BlockSyntheticNode}: a small crystal; right-click with ethereal essence (an essentia crystal) to add capacity. */
public final class EtherealShardBlock extends BaseEntityBlock {
    public static final MapCodec<EtherealShardBlock> CODEC = simpleCodec(EtherealShardBlock::new);
    private static final VoxelShape SHAPE = Block.box(4.8, 4.8, 4.8, 11.2, 11.2, 11.2);

    public EtherealShardBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EtherealShardBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, THMachines.ETHEREAL_SHARD_BE.get(), (l, p, s, be) -> be.serverTick(l, p));
    }

    /** Adds capacity for the whole held stack of one aspect of wisp essence (as the original consumed the stack). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        AspectInstance essence = stack.get(THDataComponents.WISP_ASPECT.get());
        if (essence != null && stack.is(THPlanar.WISP_ESSENCE.get()) && level.getBlockEntity(pos) instanceof EtherealShardBlockEntity shard) {
            if (!level.isClientSide()) {
                shard.addCapacity(essence.aspect(), stack.getCount());
                if (!player.getAbilities().instabuild) {
                    stack.setCount(0);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Breaking it drops every essence bound to it (the block itself drops through its loot table). */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof EtherealShardBlockEntity shard) {
            for (ItemStack essence : shard.essences(level)) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, essence);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
