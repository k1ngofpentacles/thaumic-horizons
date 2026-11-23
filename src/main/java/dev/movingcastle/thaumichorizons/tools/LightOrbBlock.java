package dev.movingcastle.thaumichorizons.tools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

/**
 * The Light Orb (original {@code BlockLight} / {@code BlockLightSolar}): a permanent light of level 14 placed by the Illumination focus
 * in an empty cell. It has no model (the original's render type was never set either), no collision and no drops; the selection
 * box is the small 0.3 to 0.7 cube and a hit breaks it at once. Its dye colour ({@link #COLOUR}, the vanilla dye order) tints the
 * wisps drawn from {@link #animateTick}, so the block needs no ticking block entity. The solar variant sets undead creatures on fire
 * for five seconds while they touch it.
 */
public class LightOrbBlock extends Block {
    public static final IntegerProperty COLOUR = IntegerProperty.create("colour", 0, 15);
    private static final VoxelShape SHAPE = Block.box(4.8, 4.8, 4.8, 11.2, 11.2, 11.2);
    /** Vanilla dye colours by damage value (original {@code colors[]}): black, red, green, brown, blue, purple, cyan, silver, gray, pink, lime, yellow, light blue, magenta, orange, white. */
    public static final int[] COLOURS = {1973019, 11743532, 3887386, 5320730, 2437522, 8073150, 2651799, 11250603, 4408131, 14188952, 4312372,
            14602026, 6719955, 12801229, 15435844, 15790320};
    private final boolean solar;

    public LightOrbBlock(Properties properties, boolean solar) {
        super(properties);
        this.solar = solar;
        this.registerDefaultState(this.stateDefinition.any().setValue(COLOUR, 11));
    }

    public boolean isSolar() {
        return this.solar;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COLOUR);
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
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (this.solar && !level.isClientSide() && entity.getType().is(EntityTypeTags.UNDEAD) && !entity.fireImmune()) {
            entity.setRemainingFireTicks(Math.max(entity.getRemainingFireTicks(), 100));
        }
    }

    /** The visible half of the orb: a few wisps of the dye colour drifting off it (client). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        int rgb = COLOURS[Math.floorMod(state.getValue(COLOUR), 16)];
        Vector3f colour = new Vector3f(((rgb >> 16) & 255) / 255.0F, ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F);
        for (int i = 0; i < 3; i++) {
            level.addParticle(new DustParticleOptions(colour, 1.0F), pos.getX() + 0.35 + random.nextDouble() * 0.3,
                    pos.getY() + 0.35 + random.nextDouble() * 0.3, pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0.0, 0.0, 0.0);
        }
    }
}
