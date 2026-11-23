package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The five Horizons potions of the vis cluster (original {@code potion.visboost / visregen / vacuum / shock / synthesis}), with the
 * original numbers from {@code EventHandlerEntity}. The Seroconverter's affinity table feeds the last four; Vis Boost had no behaviour
 * in the original either (its table slot was bound to Vis Exhaust).
 */
public final class MachineEffects {
    private MachineEffects() {
    }

    /** Colour 6697847, beneficial, no behaviour (as the original). */
    public static final class VisBoost extends MobEffect {
        public VisBoost() {
            super(MobEffectCategory.BENEFICIAL, 6697847);
        }
    }

    /** Every (20 - 3 x amplifier) ticks a primal aspect orb of 1 appears at the entity. */
    public static final class VisGeneration extends MobEffect {
        public VisGeneration() {
            super(MobEffectCategory.BENEFICIAL, 5701759);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % Math.max(2, 20 - 3 * amplifier) == 0;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level() instanceof ServerLevel level) {
                var primal = TTAspects.PRIMALS.get(level.random.nextInt(6));
                level.addFreshEntity(new EntityAspectOrb(level, entity.getX(), entity.getY(), entity.getZ(), primal, 1));
            }
            return true;
        }
    }

    /** Pulls dropped items within 10 + 2 x amplifier blocks toward the entity (0.1 per tick, speed capped at 0.35 per axis). */
    public static final class ItemVacuum extends MobEffect {
        public ItemVacuum() {
            super(MobEffectCategory.BENEFICIAL, 4210752);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide()) {
                return true;
            }
            double range = 10.0 + 2 * amplifier;
            List<ItemEntity> items = entity.level().getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(range));
            Vec3 centre = entity.position().add(0.0, entity.getBbHeight() / 2.0, 0.0);
            for (ItemEntity item : items) {
                if (!item.isAlive() || item.position().distanceToSqr(centre) > range * range) {
                    continue;
                }
                Vec3 away = item.position().subtract(centre);
                double len = away.length();
                if (len < 1.0E-4) {
                    continue;
                }
                Vec3 motion = item.getDeltaMovement().subtract(away.scale(0.1 / len));
                item.setDeltaMovement(clamp(motion.x), clamp(motion.y), clamp(motion.z));
                item.hurtMarked = true;
            }
            return true;
        }

        private static double clamp(double v) {
            return Math.max(-0.35, Math.min(0.35, v));
        }
    }

    /** Each tick every other living thing within 10 blocks has a (2 x (1 + amplifier))% chance of a 1 point arc. */
    public static final class StaticShock extends MobEffect {
        public StaticShock() {
            super(MobEffectCategory.HARMFUL, 11513861);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return true;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (!(entity.level() instanceof ServerLevel level)) {
                return true;
            }
            AABB box = entity.getBoundingBox().inflate(10.0);
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != entity && e.isAlive())) {
                if (level.random.nextInt(1000) >= 20 * (1 + amplifier) || other.distanceToSqr(entity) > 100.0) {
                    continue;
                }
                DamageSource source = entity instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().magic();
                other.hurt(source, 1.0F);
                Vec3 from = entity.position().add(0.0, entity.getBbHeight() / 2.0, 0.0);
                Vec3 to = other.position().add(0.0, other.getBbHeight() / 2.0, 0.0);
                for (int i = 0; i <= 8; i++) {
                    Vec3 p = from.lerp(to, i / 8.0);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
                }
                level.playSound(null, entity.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.2F,
                        1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F);
            }
            return true;
        }
    }

    /** In daylight under open sky, every (15 - 2 x amplifier) ticks heals 0.5 and feeds a player one point of food with 0.5 saturation. */
    public static final class Photosynthesis extends MobEffect {
        public Photosynthesis() {
            super(MobEffectCategory.BENEFICIAL, 3253280);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
            return duration % Math.max(2, 15 - 2 * amplifier) == 0;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (!entity.level().isClientSide() && entity.level().isDay() && entity.level().canSeeSky(entity.blockPosition())) {
                entity.heal(0.5F);
                if (entity instanceof Player player) {
                    player.getFoodData().eat(1, 0.5F);
                }
            }
            return true;
        }
    }
}
