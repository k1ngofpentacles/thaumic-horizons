package dev.movingcastle.thaumichorizons.entity;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The Lost Soul (original {@code EntitySoul}): a harmless wisp of a soul that drifts about. Only reachable by spawn egg. Immune to
 * damage; the Containment focus gives a soul jar for it instead of capturing the entity ({@link dev.movingcastle.thaumichorizons.jar.Jars#capture}).
 * Moves as the original wisp: a waypoint within 16 blocks, a push of 0.1 every 2 to 6 ticks when the way is clear.
 * Not an {@code Enemy} here (the original was an {@code IMob}), so peaceful difficulty does not remove it.
 */
public final class LostSoul extends FlyingMob {
    private static final DustParticleOptions CYAN = new DustParticleOptions(new Vector3f(0.0F, 1.0F, 1.0F), 0.6F);

    @Nullable
    private Vec3 waypoint;
    private int courseCooldown;

    public LostSoul(EntityType<? extends LostSoul> type, Level level) {
        super(type, level);
        this.xpReward = 5;
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return FlyingMob.createMobAttributes().add(Attributes.MAX_HEALTH, 1.0).add(Attributes.FLYING_SPEED, 0.4);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && super.hurt(source, amount);
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel level, DamageSource source, boolean recentlyHit) {
    }

    @Override
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader level) {
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return TTSounds.WISPLIVE.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FIRE_EXTINGUISH;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return TTSounds.WISPDEAD.get();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Vec3 here = this.position();
        if (this.waypoint == null || this.waypoint.distanceToSqr(here) < 1.0 || this.waypoint.distanceToSqr(here) > 3600.0) {
            this.waypoint = here.add((this.random.nextFloat() * 2.0F - 1.0F) * 16.0, (this.random.nextFloat() * 2.0F - 1.0F) * 16.0,
                    (this.random.nextFloat() * 2.0F - 1.0F) * 16.0);
        }
        if (this.courseCooldown-- <= 0) {
            this.courseCooldown = 2 + this.random.nextInt(5);
            Vec3 delta = this.waypoint.subtract(here);
            double dist = delta.length();
            if (dist > 1.0E-4 && this.clear(delta, dist)) {
                this.setDeltaMovement(this.getDeltaMovement().add(delta.scale(0.1 / dist)));
            } else {
                this.waypoint = here;
            }
        }
        Vec3 v = this.getDeltaMovement();
        if (v.horizontalDistanceSqr() > 1.0E-6) {
            this.setYRot(-((float) Math.atan2(v.x, v.z)) * (180.0F / (float) Math.PI));
            this.yBodyRot = this.getYRot();
        }
    }

    /** Original {@code isCourseTraversable}: nothing in the way, the target is not liquid and has ground within 10 blocks below. */
    private boolean clear(Vec3 delta, double dist) {
        Vec3 step = delta.scale(1.0 / dist);
        AABB box = this.getBoundingBox();
        for (int i = 1; i < (int) dist; i++) {
            if (!this.level().noCollision(this, box.move(step.scale(i)))) {
                return false;
            }
        }
        BlockPos target = BlockPos.containing(this.waypoint);
        if (!this.level().getFluidState(target).isEmpty()) {
            return false;
        }
        for (int dy = 0; dy <= 10; dy++) {
            if (!this.level().getBlockState(target.below(dy)).isAir()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() && this.random.nextBoolean()) {
            this.level().addParticle(CYAN, this.getX() + (this.random.nextDouble() - 0.5) * 1.4, this.getY() + 0.45 + (this.random.nextDouble() - 0.5) * 1.4,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 1.4, 0.0, 0.0, 0.0);
        }
    }

    public static boolean canSpawn(EntityType<LostSoul> type, net.minecraft.world.level.LevelAccessor level, MobSpawnType reason, BlockPos pos,
                                   net.minecraft.util.RandomSource random) {
        return true;
    }
}
