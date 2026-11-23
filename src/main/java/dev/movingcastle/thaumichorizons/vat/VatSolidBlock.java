package dev.movingcastle.thaumichorizons.vat;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THVat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** The planks parts of the vat (original {@code BlockVatSolid}, metas 4-7): the {@link #ROLE} says which. */
public class VatSolidBlock extends BaseEntityBlock {
    public static final MapCodec<VatSolidBlock> CODEC = simpleCodec(VatSolidBlock::new);
    public static final EnumProperty<VatRole> ROLE = EnumProperty.create("role", VatRole.class);

    /** Look only: the compass side of the controller, and whether this is the base layer (else the lid layer). */
    public static final EnumProperty<VatSlot> SLOT = EnumProperty.create("slot", VatSlot.class);
    public static final BooleanProperty LOW = BooleanProperty.create("low");

    public VatSolidBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ROLE, VatRole.SHELL).setValue(SLOT, VatSlot.CENTRE).setValue(LOW, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ROLE, SLOT, LOW);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (state.getValue(ROLE)) {
            case CONTROLLER -> new VatBlockEntity(pos, state);
            case CONNECTOR -> new VatInletBlockEntity(pos, state);
            default -> null;
        };
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (state.getValue(ROLE) != VatRole.CONTROLLER) {
            return null;
        }
        return createTickerHelper(type, THVat.CONTROLLER.get(),
                level.isClientSide() ? VatBlockEntity::clientTick : VatBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return VatStructure.activateWithItem(level, pos, player, hand, stack, state.getValue(ROLE) == VatRole.CONTROLLER);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return VatStructure.activate(level, pos, player, state.getValue(ROLE) == VatRole.CONTROLLER);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        VatStructure.partRemoved(level, pos, state, newState);
        super.onRemove(state, level, pos, newState, moved);
    }
}
