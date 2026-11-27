package dev.movingcastle.thaumichorizons.golem;

import com.leclowndu93150.thaumaturge.content.golem.ai.GolemSpaceNavigation;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * A golem without a core stays with its creator (original {@code EntityAIFollowPlayer}): it sets off once the owner is
 * {@code start} blocks away, walks until within {@code stop}, and, when no path gets it any closer to an owner 12 or more blocks
 * away, appears beside them. The host's own follow goal only teleports constructs that are not golems, since 1.1.1.
 */
final class GolemFollowOwnerGoal extends Goal {
    private static final int REPATH_TICKS = 10;
    private static final double TELEPORT_SQR = 12.0 * 12.0;
    /** Half the side of the square around the owner whose rim takes the teleporting golem. */
    private static final int RING = 2;

    private final EntityPowderGolem golem;
    private final double speed;
    private final float start;
    private final float stop;
    private LivingEntity owner;
    private int repathIn;
    private float waterMalus;

    GolemFollowOwnerGoal(EntityPowderGolem golem, double speed, float start, float stop) {
        this.golem = golem;
        this.speed = speed;
        this.start = start;
        this.stop = stop;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity candidate = this.golem.getOwner();
        if (candidate == null || !candidate.isAlive() || this.golem.distanceToSqr(candidate) < this.start * this.start) {
            return false;
        }
        this.owner = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.owner != null && this.owner.isAlive() && this.owner.level() == this.golem.level()
                && !this.golem.getNavigation().isDone() && this.golem.distanceToSqr(this.owner) > this.stop * this.stop;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.repathIn = 0;
        this.waterMalus = this.golem.getPathfindingMalus(PathType.WATER);
        this.golem.setPathfindingMalus(PathType.WATER, 0.0F);   // original: follows through water
    }

    @Override
    public void stop() {
        this.owner = null;
        this.golem.getNavigation().stop();
        this.golem.setPathfindingMalus(PathType.WATER, this.waterMalus);
    }

    @Override
    public void tick() {
        if (this.owner == null) {
            return;
        }
        this.golem.getLookControl().setLookAt(this.owner, 10.0F, this.golem.getMaxHeadXRot());
        if (--this.repathIn > 0) {
            return;
        }
        this.repathIn = adjustedTickDelay(REPATH_TICKS);
        if (!approach(this.owner) && !this.golem.isLeashed() && this.golem.distanceToSqr(this.owner) >= TELEPORT_SQR) {
            teleportBeside(this.owner);
        }
    }

    /** Whether the golem is on its way, or the host is still working out a route over a ship. */
    private boolean approach(LivingEntity target) {
        boolean moving = this.golem.getNavigation().moveTo(target, this.speed);
        if (this.golem.getNavigation() instanceof GolemSpaceNavigation spaces && (spaces.hasPendingSearch() || spaces.hasReadySearch())) {
            return true;
        }
        Path path = this.golem.getNavigation().getPath();
        // A path of one node that falls short only leads where the golem already stands (the original found no path then).
        return moving && (path == null || path.canReach() || path.getNodeCount() > 1);
    }

    /** The first free spot, with a floor, on the rim of the 5 x 5 square around the target, at the target's height. */
    private void teleportBeside(LivingEntity target) {
        Level level = this.golem.level();
        int x = Mth.floor(target.getX());
        int y = Mth.floor(target.getBoundingBox().minY);
        int z = Mth.floor(target.getZ());
        for (int dx = -RING; dx <= RING; dx++) {
            for (int dz = -RING; dz <= RING; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != RING) {
                    continue;
                }
                BlockPos feet = new BlockPos(x + dx, y, z + dz);
                BlockPos floor = feet.below();
                if (level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP) && open(level, feet) && open(level, feet.above())) {
                    this.golem.moveTo(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, this.golem.getYRot(), this.golem.getXRot());
                    this.golem.getNavigation().stop();
                    return;
                }
            }
        }
    }

    private static boolean open(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isCollisionShapeFullBlock(level, pos);
    }
}
