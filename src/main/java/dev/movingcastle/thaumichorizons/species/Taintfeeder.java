package dev.movingcastle.thaumichorizons.species;

import com.leclowndu93150.thaumaturge.content.taint.ecology.TaintBiomeManager;
import com.leclowndu93150.thaumaturge.registry.TTBlockTags;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code EntityTaintPig} (Taintfeeder): a pig symbiotic with an ethereal bloom. It is immune to the taint's mob effects
 * (flux taint, vis exhaust, infectious vis exhaust: removed each tick) and eats taint: a taint block within reach (the
 * {@code thaumaturge:taint_blocks} tag) is removed, and grass in a tainted biome becomes dirt; each bite heals 1 and gives the
 * column back its clean biome. Loot: a vanilla pig's.
 *
 * <p>Deviations: the original set the biome of a bitten column to Plains; here Thaumaturge restores the column's own clean
 * biome ({@link TaintBiomeManager#restoreColumn}). The original's cooldown (20 and 10 selector passes at one pass per 3 ticks)
 * is 60 and 30 ticks.
 */
public class Taintfeeder extends Pig {
    public static final int TAINT_COOLDOWN = 60;
    public static final int GRASS_COOLDOWN = 30;

    public Taintfeeder(EntityType<? extends Pig> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(9, new EatTaintGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        remove(TTMobEffects.FLUX_TAINT);
        remove(TTMobEffects.VIS_EXHAUST);
        remove(TTMobEffects.INFECTIOUS_VIS_EXHAUST);
    }

    private void remove(Holder<MobEffect> effect) {
        if (hasEffect(effect)) {
            removeEffect(effect);
        }
    }

    /** What the pig can eat at {@code pos}: a taint block with air above, or grass in a tainted biome. */
    public static boolean edible(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(TTBlockTags.TAINT_BLOCKS)) {
            return level.isEmptyBlock(pos.above());
        }
        return state.is(Blocks.GRASS_BLOCK) && TaintBiomeManager.isTainted(level, pos);
    }

    /** Eats the block at {@code pos} (see {@link #edible}); returns whether anything was eaten. */
    public boolean eat(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.is(TTBlockTags.TAINT_BLOCKS)) {
            level.levelEvent(2001, pos, Block.getId(state));
            level.removeBlock(pos, false);
        } else if (state.is(Blocks.GRASS_BLOCK) && TaintBiomeManager.isTainted(level, pos)) {
            level.setBlock(pos, Blocks.DIRT.defaultBlockState(), 3);
        } else {
            return false;
        }
        TaintBiomeManager.restoreColumn(level, pos);
        playSound(SoundEvents.PLAYER_BURP, 0.5F, random.nextFloat() * 0.2F + 0.9F);
        heal(1.0F);
        return true;
    }

    /** Original {@code EntityAIEatTaint}. */
    public static final class EatTaintGoal extends Goal {
        private final Taintfeeder pig;
        @Nullable
        private BlockPos target;
        private int count;
        private int cooldown;

        public EatTaintGoal(Taintfeeder pig) {
            this.pig = pig;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (!(pig.level() instanceof ServerLevel level) || pig.isBaby()) {
                return false;
            }
            target = find(level);
            return target != null;
        }

        /** The 5x5x5 cube around the pig first, then 30 random tries within 8 blocks and 2 up or down. */
        @Nullable
        private BlockPos find(ServerLevel level) {
            BlockPos base = pig.blockPosition();
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int x = -2; x <= 2; x++) {
                for (int y = -2; y <= 2; y++) {
                    for (int z = -2; z <= 2; z++) {
                        p.set(base.getX() + x, base.getY() + y, base.getZ() + z);
                        if (edible(level, p)) {
                            return p.immutable();
                        }
                    }
                }
            }
            for (int i = 0; i < 30; i++) {
                p.set(base.getX() + pig.getRandom().nextInt(17) - 8, base.getY() + pig.getRandom().nextInt(5) - 2,
                        base.getZ() + pig.getRandom().nextInt(17) - 8);
                if (level.hasChunkAt(p) && edible(level, p)) {
                    return p.immutable();
                }
            }
            return null;
        }

        @Override
        public void start() {
            count = 500;
            if (target != null) {
                pig.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return count-- > 0 && target != null && !pig.getNavigation().isDone();
        }

        @Override
        public void stop() {
            target = null;
            pig.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (target == null || !(pig.level() instanceof ServerLevel level)) {
                return;
            }
            pig.getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
            if (pig.distanceToSqr(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5) <= 4.0) {
                boolean taint = level.getBlockState(target).is(TTBlockTags.TAINT_BLOCKS);
                if (pig.eat(level, target)) {
                    cooldown = taint ? TAINT_COOLDOWN : GRASS_COOLDOWN;
                }
                target = null;
            }
        }
    }
}
