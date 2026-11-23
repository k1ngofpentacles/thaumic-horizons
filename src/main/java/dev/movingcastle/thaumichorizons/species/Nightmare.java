package dev.movingcastle.thaumichorizons.species;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code EntityNightmare extends EntityEndersteed}: an Endersteed infused with an artifact of the Nether. It blinks like
 * one unless the jump bar is released at 90 or more, in which case it blasts a hole between the Overworld and the Nether and
 * carries its rider through to the nearest open space within 16 blocks of the matching coordinates (x and z scaled 8:1, as a
 * portal would). No portal is left. It is immune to fire, walks on and through lava, scorches grass to dirt, burns away leaves,
 * webs, vines and plants it touches, and webs do not slow it.
 *
 * <p>Bug fixes: it no longer matches a plain horse's infusion (the recipe's input is the exact Endersteed type); a rider that is
 * not a player (or none) cannot crash it (every passenger travels with it); the arrival search stays below the Nether's roof,
 * never picks a lava floor, and the blast is made after it has left, so its rider is not caught in it.
 */
public class Nightmare extends Endersteed {
    public static final int PLANE_POWER = 90;
    public static final int SEARCH_RADIUS = 16;
    public static final float BLAST_POWER = 2.0F;

    public Nightmare(EntityType<? extends Horse> type, Level level) {
        super(type, level);
    }

    /** The dimension a plane shift from {@code level} goes to, or null when it is neither the Overworld nor the Nether. */
    @Nullable
    public static ServerLevel destination(ServerLevel level) {
        if (level.dimension() == Level.OVERWORLD) {
            return level.getServer().getLevel(Level.NETHER);
        }
        if (level.dimension() == Level.NETHER) {
            return level.getServer().getLevel(Level.OVERWORLD);
        }
        return null;
    }

    @Override
    public void onJumpRelease(int power) {
        if (power >= PLANE_POWER && level() instanceof ServerLevel server && planeShift(server)) {
            return;
        }
        super.onJumpRelease(power);
    }

    /** The Overworld/Nether jump; false (nothing happens) when there is no destination or no open space there. */
    public boolean planeShift(ServerLevel from) {
        ServerLevel to = destination(from);
        if (to == null) {
            return false;
        }
        double scale = to.dimension() == Level.NETHER ? 1.0 / 8.0 : 8.0;
        var border = to.getWorldBorder();
        double x = Math.max(border.getMinX() + 1.0, Math.min(border.getMaxX() - 1.0, getX() * scale));
        double z = Math.max(border.getMinZ() + 1.0, Math.min(border.getMaxZ() - 1.0, getZ() * scale));
        Vec3 hole = findHole(to, x, getY(), z, SEARCH_RADIUS);
        if (hole == null) {
            return false;
        }
        Vec3 origin = position().add(0.0, getBbHeight() / 2.0, 0.0);
        changeDimension(new DimensionTransition(to, hole, Vec3.ZERO, getYRot(), getXRot(), DimensionTransition.PLAY_PORTAL_SOUND));
        // the blast, where it left from (fire and block damage as the mob rules allow)
        from.explode(null, origin.x, origin.y, origin.z, BLAST_POWER, true, Level.ExplosionInteraction.MOB);
        return true;
    }

    /**
     * The open space nearest {@code (x, y, z)} within {@code radius} columns: a floor that is not liquid and not lava, free room
     * for a horse and a rider above it, and everything below the Nether's roof. Null when there is none.
     */
    @Nullable
    public static Vec3 findHole(ServerLevel level, double x, double y, double z, int radius) {
        int top = Math.min(level.getMaxBuildHeight() - 1, level.getMinBuildHeight() + level.getLogicalHeight() - 6);
        int cx = Mth.floor(x);
        int cz = Mth.floor(z);
        double bestCost = Double.MAX_VALUE;
        Vec3 best = null;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int bx = cx + dx;
                int bz = cz + dz;
                double flat = (bx + 0.5 - x) * (bx + 0.5 - x) + (bz + 0.5 - z) * (bz + 0.5 - z);
                if (flat >= bestCost) {
                    continue;
                }
                int air = 0;
                for (int by = top; by > level.getMinBuildHeight(); by--) {
                    pos.set(bx, by, bz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir() || (state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty())) {
                        air++;
                        continue;
                    }
                    // `by` is a non-air cell; the air run above it is `air` cells high
                    if (air >= 4 && isFloor(level, pos, state)) {
                        double cost = flat + (by + 1 - y) * (by + 1 - y);
                        if (cost < bestCost && roomAbove(level, bx, by + 1, bz)) {
                            bestCost = cost;
                            best = new Vec3(bx + 0.5, by + 1, bz + 0.5);
                        }
                    }
                    air = 0;
                }
            }
        }
        return best;
    }

    private static boolean isFloor(Level level, BlockPos pos, BlockState state) {
        FluidState fluid = state.getFluidState();
        return fluid.isEmpty() && !state.is(Blocks.MAGMA_BLOCK) && !state.is(BlockTags.FIRE) && state.isFaceSturdy(level, pos, Direction.UP);
    }

    /** Room for the horse's body and a rider (1.4 wide, 2.8 high) with no liquid in it. */
    private static boolean roomAbove(Level level, int x, int y, int z) {
        AABB box = new AABB(x + 0.5 - 0.7, y, z + 0.5 - 0.7, x + 0.5 + 0.7, y + 2.8, z + 0.5 + 0.7);
        return level.noCollision(box) && !level.containsAnyLiquid(box);
    }

    // ------------------------------------------------------------------ the body

    /** It stands on lava as on ground (and so wades through it). */
    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return fluid.is(FluidTags.LAVA);
    }

    @Override
    public void tick() {
        // in lava it floats up (0.1 a tick, at most 0.25 up); over lava it never falls
        if (isInLava()) {
            Vec3 motion = getDeltaMovement();
            setDeltaMovement(motion.x, Math.min(motion.y + 0.1, 0.25), motion.z);
            setOnGround(true);
            fallDistance = 0.0F;
        } else if (level().getFluidState(blockPosition().below()).is(FluidTags.LAVA)) {
            setOnGround(true);
            fallDistance = 0.0F;
            Vec3 motion = getDeltaMovement();
            if (motion.y < 0.0) {
                setDeltaMovement(motion.x, 0.0, motion.z);
            }
        }
        super.tick();
        if (!level().isClientSide) {
            scorch();
        } else if (onGround() && getDeltaMovement().horizontalDistanceSqr() > 1.0E-4) {
            level().addParticle(ParticleTypes.FLAME, getRandomX(0.5), getY() + 0.05, getRandomZ(0.5), 0.0, 0.02, 0.0);
        }
    }

    /** Grass under it turns to dirt; leaves, webs, vines and plants in its cell and the one above are burnt away. */
    private void scorch() {
        BlockPos below = blockPosition().below();
        if (level().getBlockState(below).is(Blocks.GRASS_BLOCK)) {
            level().setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
            puff(below.getX() + 0.5, below.getY() + 1.0, below.getZ() + 0.5, 10);
        }
        BlockPos feet = blockPosition();
        for (int i = 0; i < 2; i++) {
            BlockPos at = feet.above(i);
            if (burnable(level().getBlockState(at))) {
                level().removeBlock(at, false);
                puff(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 0.5, 15);
            }
        }
    }

    public static boolean burnable(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }
        return state.is(BlockTags.LEAVES) || state.is(Blocks.COBWEB) || state.is(Blocks.VINE) || state.is(BlockTags.REPLACEABLE_BY_TREES)
                || state.is(BlockTags.FLOWERS) || state.is(BlockTags.SAPLINGS) || state.is(BlockTags.CROPS);
    }

    private void puff(double x, double y, double z, int count) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, x, y, z, count, 0.3, 0.2, 0.3, 0.02);
            server.sendParticles(ParticleTypes.SMOKE, x, y, z, count / 2, 0.3, 0.2, 0.3, 0.01);
        }
    }

    /** Webs and the like do not slow it, and landing in one does not hurt. */
    @Override
    public void makeStuckInBlock(BlockState state, Vec3 multiplier) {
        fallDistance = 0.0F;
    }
}
