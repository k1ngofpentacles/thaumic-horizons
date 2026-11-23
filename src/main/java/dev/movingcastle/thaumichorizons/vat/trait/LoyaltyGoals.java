package dev.movingcastle.thaumichorizons.vat.trait;

import dev.movingcastle.thaumichorizons.vat.InfusionData;
import java.util.EnumSet;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** The goals Instilled Loyalty gives (original {@code SitTH}, {@code FollowOwnerTH}, {@code OwnerHurtByTargetTH}, ...). */
final class LoyaltyGoals {
    private LoyaltyGoals() {
    }

    @Nullable
    static Player owner(Mob mob) {
        UUID id = InfusionData.of(mob).owner().orElse(null);
        return id == null || !(mob.level() instanceof ServerLevel level) ? null : level.getPlayerByUUID(id);
    }

    static boolean sitting(Mob mob) {
        return InfusionData.of(mob).sitting();
    }

    /** Stand still while told to wait. */
    static final class SitGoal extends Goal {
        private final PathfinderMob mob;

        SitGoal(PathfinderMob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.JUMP, Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return sitting(mob) && !mob.isInWaterOrBubble() && mob.onGround();
        }

        @Override
        public void start() {
            mob.getNavigation().stop();
            mob.setTarget(null);
        }
    }

    /** Melee: the creature's own damage when it has any, otherwise 2 (a cow defends its owner too). */
    static final class AttackGoal extends MeleeAttackGoal {
        private final PathfinderMob self;

        AttackGoal(PathfinderMob mob) {
            super(mob, 1.0, true);
            this.self = mob;
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (self.getAttribute(Attributes.ATTACK_DAMAGE) != null) {
                super.checkAndPerformAttack(target);
            } else if (canPerformAttack(target)) {
                resetAttackCooldown();
                self.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                target.hurt(self.damageSources().mobAttack(self), 2.0F);
            }
        }
    }

    /** Follow the owner: close in beyond 10 blocks, stop at 2, jump to them beyond 12 (original {@code FollowOwnerTH(1.0, 10, 2)}). */
    static final class FollowOwnerGoal extends Goal {
        private final PathfinderMob mob;
        private final double speed;
        private final float start;
        private final float stop;
        @Nullable
        private Player owner;
        private int recalc;

        FollowOwnerGoal(PathfinderMob mob, double speed, float start, float stop) {
            this.mob = mob;
            this.speed = speed;
            this.start = start;
            this.stop = stop;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player o = owner(mob);
            if (o == null || o.isSpectator() || sitting(mob) || mob.distanceToSqr(o) < start * start) {
                return false;
            }
            owner = o;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && owner.isAlive() && !sitting(mob) && !mob.getNavigation().isDone() && mob.distanceToSqr(owner) > stop * stop;
        }

        @Override
        public void start() {
            recalc = 0;
        }

        @Override
        public void stop() {
            owner = null;
            mob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (owner == null) {
                return;
            }
            mob.getLookControl().setLookAt(owner, 10.0F, mob.getMaxHeadXRot());
            if (--recalc <= 0) {
                recalc = 10;
                if (mob.distanceToSqr(owner) >= 144.0) {
                    jumpNear(owner);
                } else {
                    mob.getNavigation().moveTo(owner, speed);
                }
            }
        }

        private void jumpNear(Player o) {
            BlockPos at = o.blockPosition();
            for (int i = 0; i < 10; i++) {
                int dx = mob.getRandom().nextInt(7) - 3;
                int dz = mob.getRandom().nextInt(7) - 3;
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
                    continue;
                }
                BlockPos p = at.offset(dx, mob.getRandom().nextInt(3) - 1, dz);
                if (mob.level().getBlockState(p.below()).isSolid() && mob.level().noCollision(mob, mob.getBoundingBox().move(
                        p.getX() + 0.5 - mob.getX(), p.getY() - mob.getY(), p.getZ() + 0.5 - mob.getZ()))) {
                    mob.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, mob.getYRot(), mob.getXRot());
                    mob.getNavigation().stop();
                    return;
                }
            }
        }
    }

    /** Attack whoever hurt the owner. */
    static final class OwnerHurtByTargetGoal extends TargetGoal {
        private final PathfinderMob self;
        @Nullable
        private LivingEntity attacker;
        private int seen;

        OwnerHurtByTargetGoal(PathfinderMob mob) {
            super(mob, false);
            this.self = mob;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            Player o = owner(self);
            if (o == null || sitting(self)) {
                return false;
            }
            attacker = o.getLastHurtByMob();
            return o.getLastHurtByMobTimestamp() != seen && attacker != null && valid(self, o, attacker)
                    && canAttack(attacker, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            self.setTarget(attacker);
            Player o = owner(self);
            if (o != null) {
                seen = o.getLastHurtByMobTimestamp();
            }
            super.start();
        }
    }

    /** Attack whatever the owner attacked. */
    static final class OwnerHurtTargetGoal extends TargetGoal {
        private final PathfinderMob self;
        @Nullable
        private LivingEntity victim;
        private int seen;

        OwnerHurtTargetGoal(PathfinderMob mob) {
            super(mob, false);
            this.self = mob;
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            Player o = owner(self);
            if (o == null || sitting(self)) {
                return false;
            }
            victim = o.getLastHurtMob();
            return o.getLastHurtMobTimestamp() != seen && victim != null && valid(self, o, victim)
                    && canAttack(victim, TargetingConditions.DEFAULT);
        }

        @Override
        public void start() {
            self.setTarget(victim);
            Player o = owner(self);
            if (o != null) {
                seen = o.getLastHurtMobTimestamp();
            }
            super.start();
        }
    }

    /** Never the owner, itself, or another creature loyal to the same owner. */
    private static boolean valid(Mob self, Player owner, LivingEntity target) {
        if (target == owner || target == self) {
            return false;
        }
        return !target.getData(dev.movingcastle.thaumichorizons.registry.THInfusion.INFUSION).owner().map(owner.getUUID()::equals).orElse(false);
    }
}
