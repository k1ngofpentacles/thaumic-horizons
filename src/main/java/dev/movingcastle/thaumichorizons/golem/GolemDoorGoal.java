package dev.movingcastle.thaumichorizons.golem;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;

/**
 * A walking golem opens the wooden door its path leads through and closes it a moment later (original TC4 {@code AIOpenDoor}, close
 * after). It behaves as vanilla's {@code OpenDoorGoal(mob, true)}, which refuses any navigation that is not a
 * {@code GroundPathNavigation}, and so refuses Thaumaturge's wrapper for ship decks. Runs only while the golem is bumping into
 * something.
 */
final class GolemDoorGoal extends Goal {
    private static final int HOLD_TICKS = 20;
    private static final double REACH_SQR = 2.25;

    private final Mob mob;
    private BlockPos door = BlockPos.ZERO;
    private int ticksLeft;

    GolemDoorGoal(Mob mob) {
        this.mob = mob;
    }

    @Override
    public boolean canUse() {
        if (!this.mob.horizontalCollision) {
            return false;
        }
        Path path = this.mob.getNavigation().getPath();
        if (path == null || path.isDone()) {
            return false;
        }
        int end = Math.min(path.getNextNodeIndex() + 2, path.getNodeCount());
        for (int i = 0; i < end; i++) {
            Node node = path.getNode(i);
            BlockPos upper = new BlockPos(node.x, node.y + 1, node.z);
            if (this.mob.distanceToSqr(upper.getX(), this.mob.getY(), upper.getZ()) <= REACH_SQR && isWoodenDoor(upper)) {
                this.door = upper;
                return true;
            }
        }
        this.door = this.mob.blockPosition().above();
        return isWoodenDoor(this.door);
    }

    @Override
    public boolean canContinueToUse() {
        return this.ticksLeft > 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        this.ticksLeft = HOLD_TICKS;
        setOpen(true);
    }

    @Override
    public void tick() {
        this.ticksLeft--;
    }

    @Override
    public void stop() {
        setOpen(false);
    }

    private boolean isWoodenDoor(BlockPos pos) {
        return DoorBlock.isWoodenDoor(this.mob.level(), pos);
    }

    private void setOpen(boolean open) {
        BlockState state = this.mob.level().getBlockState(this.door);
        if (state.getBlock() instanceof DoorBlock block) {
            block.setOpen(this.mob, this.mob.level(), state, this.door, open);
        }
    }
}
