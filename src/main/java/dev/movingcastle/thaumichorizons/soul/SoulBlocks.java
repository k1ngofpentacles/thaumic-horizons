package dev.movingcastle.thaumichorizons.soul;

import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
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

/** The four soul machine blocks. They are drawn by block entity renderers (shapes follow the original models, flipped upright). */
public final class SoulBlocks {
    private SoulBlocks() {
    }

    private abstract static class Base extends BaseEntityBlock {
        private final VoxelShape shape;

        Base(Properties properties, VoxelShape shape) {
            super(properties);
            this.shape = shape;
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.ENTITYBLOCK_ANIMATED;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return this.shape;
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        /** Drops a machine's inventory when it is broken. */
        void dropInventory(BlockState state, Level level, BlockPos pos, BlockState newState) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SoulMachineBlockEntity be) {
                Containers.dropContents(level, pos, be);
            }
        }
    }

    // ---------------------------------------------------------------- Soul Sieve
    public static final class Sieve extends Base {
        public static final MapCodec<Sieve> CODEC = simpleCodec(Sieve::new);
        private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 10, 0, 16, 16, 16), Block.box(4, 4, 4, 12, 10, 12), Block.box(6, 0, 6, 10, 4, 10));

        public Sieve(Properties properties) {
            super(properties, SHAPE);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SoulSieveBlockEntity(pos, state);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide()
                    ? createTickerHelper(type, THBlocks.SOUL_SIEVE_BLOCK_ENTITY.get(), SoulSieveBlockEntity::clientTick)
                    : createTickerHelper(type, THBlocks.SOUL_SIEVE_BLOCK_ENTITY.get(), SoulSieveBlockEntity::serverTick);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SoulSieveBlockEntity be && player instanceof ServerPlayer server) {
                server.openMenu(new SimpleMenuProvider((id, inv, p) -> new SoulSieveMenu(id, inv, be, be.data),
                        Component.translatable("container.thaumichorizons.soul_sieve")), buf -> buf.writeBlockPos(pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
            this.dropInventory(state, level, pos, newState);
            super.onRemove(state, level, pos, newState, moving);
        }
    }

    // ---------------------------------------------------------------- Inspiratron
    public static final class Inspiratron extends Base {
        public static final MapCodec<Inspiratron> CODEC = simpleCodec(Inspiratron::new);
        private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 1, 16), Block.box(3, 1, 3, 13, 14, 13));

        public Inspiratron(Properties properties) {
            super(properties, SHAPE);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new InspiratronBlockEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof InspiratronBlockEntity be && player instanceof ServerPlayer server) {
                server.openMenu(new SimpleMenuProvider((id, inv, p) -> new InspiratronMenu(id, inv, be, be.data),
                        Component.translatable("container.thaumichorizons.inspiratron")), buf -> buf.writeBlockPos(pos));
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
            this.dropInventory(state, level, pos, newState);
            super.onRemove(state, level, pos, newState, moving);
        }
    }

    // ---------------------------------------------------------------- Soulforge
    public static final class Soulforge extends Base {
        public static final MapCodec<Soulforge> CODEC = simpleCodec(Soulforge::new);
        private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 8, 16), Block.box(3, 8, 3, 13, 16, 13));

        public Soulforge(Properties properties) {
            super(properties, SHAPE);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SoulforgeBlockEntity(pos, state);
        }

        @Nullable
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide() ? null : createTickerHelper(type, THBlocks.SOULFORGE_BLOCK_ENTITY.get(), SoulforgeBlockEntity::serverTick);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (level.getBlockEntity(pos) instanceof SoulforgeBlockEntity be) {
                if (level.isClientSide()) {
                    return dev.movingcastle.thaumichorizons.jar.Jars.isEmptyJar(stack) && be.souls() > 0
                            ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
                }
                if (be.activate(player, stack)) {
                    return ItemInteractionResult.CONSUME;
                }
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
    }

    // ---------------------------------------------------------------- Soul Beacon
    public static final class Beacon extends Base {
        public static final MapCodec<Beacon> CODEC = simpleCodec(Beacon::new);
        private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 1, 16), Block.box(2, 1, 2, 14, 16, 14));

        public Beacon(Properties properties) {
            super(properties, SHAPE);
        }

        @Override
        protected MapCodec<? extends BaseEntityBlock> codec() {
            return CODEC;
        }

        @Nullable
        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new SoulBeaconBlockEntity(pos, state);
        }

        /** Right-click binds the player's soul to this beacon (original: the player's entity data). */
        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide() || !(player instanceof ServerPlayer server)) {
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            SoulBinding.set(server, net.minecraft.core.GlobalPos.of(level.dimension(), pos));
            server.displayClientMessage(Component.translatable("thaumichorizons.setBeacon")
                    .withStyle(net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC), false);
            net.minecraft.server.level.ServerLevel sl = server.serverLevel();
            // a green arc from the player's eyes to the beacon, drawn as sparks
            net.minecraft.world.phys.Vec3 from = server.getEyePosition();
            net.minecraft.world.phys.Vec3 to = new net.minecraft.world.phys.Vec3(pos.getX() + 0.5, pos.getY() + 0.75, pos.getZ() + 0.5);
            for (int i = 0; i <= 12; i++) {
                net.minecraft.world.phys.Vec3 p = from.lerp(to, i / 12.0);
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
            }
            level.playSound(null, pos, com.leclowndu93150.thaumaturge.registry.TTSounds.ZAP.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            return InteractionResult.CONSUME;
        }
    }
}
