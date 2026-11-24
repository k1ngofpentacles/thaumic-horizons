package dev.movingcastle.thaumichorizons.planar.gate;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Keystone Receptacle (original {@code BlockSlot}): a keystone is slotted by right-click and taken back by an empty hand (which closes the gateway);
 * a wand opens the gateway (see {@link GateEvents}); breaking it closes the gateway and drops the keystone.
 */
public final class ReceptacleBlock extends BaseEntityBlock {
    public static final MapCodec<ReceptacleBlock> CODEC = simpleCodec(ReceptacleBlock::new);
    public static final BooleanProperty KEYSTONE = BooleanProperty.create("keystone");

    public ReceptacleBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(KEYSTONE, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KEYSTONE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReceptacleBlockEntity(pos, state);
    }

    /** Slots a keystone; false when it has no plane or the slot is taken. */
    public static boolean insert(Level level, BlockPos pos, ItemStack stack) {
        PlaneKey key = stack.get(THDataComponents.PLANE_KEY.get());
        if (key == null || !(level.getBlockEntity(pos) instanceof ReceptacleBlockEntity be) || be.key != null) {
            return false;
        }
        be.key = key;
        level.setBlock(pos, level.getBlockState(pos).setValue(KEYSTONE, true), 3);
        be.sync();
        stack.shrink(1);
        return true;
    }

    /** Takes the keystone out (closing the gateway first); returns it, or empty when there is none. */
    public static ItemStack remove(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ReceptacleBlockEntity be) || be.key == null) {
            return ItemStack.EMPTY;
        }
        if (be.open && level instanceof ServerLevel server) {
            Gateways.close(server, pos, be);
        }
        ItemStack out = KeystoneItem.imprinted(be.key);
        be.key = null;
        level.setBlock(pos, level.getBlockState(pos).setValue(KEYSTONE, false), 3);
        be.sync();
        return out;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (stack.has(THDataComponents.PLANE_KEY.get()) && !state.getValue(KEYSTONE)) {
            if (!level.isClientSide) {
                insert(level, pos, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(KEYSTONE) && player.getMainHandItem().isEmpty()) {
            if (!level.isClientSide) {
                ItemStack key = remove(level, pos);
                if (!player.getInventory().add(key)) {
                    player.drop(key, false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof ReceptacleBlockEntity be) {
            if (be.open) {
                Gateways.close(server, pos, be);
            }
            if (be.key != null) {
                Block.popResource(level, pos, KeystoneItem.imprinted(be.key));
                be.key = null;
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
