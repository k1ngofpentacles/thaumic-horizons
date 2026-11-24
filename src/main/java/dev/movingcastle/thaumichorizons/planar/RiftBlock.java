package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Planar Vortex (original {@code BlockVortex}): unbreakable, light 15, no collision, no drops, drawn by its block entity renderer.
 * The creative variant ({@code cheat}) is never hungry and never collapses. A wand right-click pops the first stored item.
 */
public final class RiftBlock extends BaseEntityBlock {
    public static final MapCodec<RiftBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(propertiesCodec(),
            com.mojang.serialization.Codec.BOOL.optionalFieldOf("cheat", false).forGetter(RiftBlock::isCheat)).apply(i, RiftBlock::new));
    private static final VoxelShape SHAPE = Block.box(4.8, 4.8, 4.8, 11.2, 11.2, 11.2);
    private final boolean cheat;

    public RiftBlock(Properties properties, boolean cheat) {
        super(properties);
        this.cheat = cheat;
    }

    public boolean isCheat() {
        return this.cheat;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RiftBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, THPlanar.RIFT_BE.get(), level.isClientSide() ? RiftBlockEntity::clientTick : RiftBlockEntity::serverTick);
    }

    /** A rift placed by hand holds one to four random aspects (a third of the time a compound, else a primal; 0 to 29 each). */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof RiftBlockEntity rift) {
            rift.setAspects(randomAspects(server, server.random));
        }
    }

    public static AspectList randomAspects(ServerLevel level, RandomSource random) {
        var registry = level.registryAccess().registryOrThrow(IAspect.REGISTRY_KEY);
        List<Holder<IAspect>> primal = new ArrayList<>();
        List<Holder<IAspect>> compound = new ArrayList<>();
        registry.holders().forEach(h -> (h.value().isPrimal() ? primal : compound).add(h));
        AspectList out = AspectList.EMPTY;
        int n = 1 + random.nextInt(4);
        for (int i = 0; i < n; i++) {
            List<Holder<IAspect>> from = random.nextInt(3) == 0 && !compound.isEmpty() ? compound : primal;
            int amount = random.nextInt(30);
            if (amount > 0) {
                out = out.add(from.get(random.nextInt(from.size())), amount);
            }
        }
        return out;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (stack.getItem() instanceof ItemWand && level.getBlockEntity(pos) instanceof RiftBlockEntity rift) {
            if (level instanceof ServerLevel server) {
                if (rift.popItem(server)) {
                    level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 0.9F + level.random.nextFloat() * 0.2F);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
