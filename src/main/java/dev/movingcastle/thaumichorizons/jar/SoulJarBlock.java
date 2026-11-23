package dev.movingcastle.thaumichorizons.jar;

import com.leclowndu93150.thaumaturge.api.casters.IInteractWithCaster;
import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The critter jar (original {@code BlockSoulJar}): a glass jar that shows the creature inside. Right-click with a wand releases the
 * creature and destroys the jar (no jar returned); breaking it by hand gives the filled jar back (loot table: copy the component).
 */
public final class SoulJarBlock extends BaseEntityBlock implements IInteractWithCaster {
    public static final MapCodec<SoulJarBlock> CODEC = simpleCodec(SoulJarBlock::new);
    /** Original hit box: x and z 3..13 px, 0..12 px high. */
    private static final VoxelShape SHAPE = net.minecraft.world.level.block.Block.box(3.0, 0.0, 3.0, 13.0, 12.0, 13.0);

    public SoulJarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoulJarBlockEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        if (level.getBlockEntity(pos) instanceof SoulJarBlockEntity jar) {
            stack.applyComponents(jar.collectComponents());
        }
        return stack;
    }

    /** Wand right-click: release a (non-soul) creature. Soul jars do nothing (original). */
    @Override
    public boolean onCasterRightClick(Level level, ItemStack wand, Player player, BlockPos pos, Direction side, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) {
            return level.getBlockEntity(pos) instanceof SoulJarBlockEntity jar && jar.creature() != null && !jar.isSoul();
        }
        return Jars.release(server, pos, player);
    }
}
