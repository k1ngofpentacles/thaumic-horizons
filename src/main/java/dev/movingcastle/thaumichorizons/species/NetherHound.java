package dev.movingcastle.thaumichorizons.species;

import dev.movingcastle.thaumichorizons.registry.THSpecies;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Original {@code EntityNetherHound}: a wolf immune to fire and lava (its entity type is fire-proof) that breathes a jet of fire
 * at its enemy. The target is its attack target, or else whoever last hurt it; it breathes while it is looking at that target
 * within 7 blocks. Each {@link Ember} does 1 damage and sets the target alight for 4 seconds. Its bite is the wolf's.
 *
 * <p>Bug fix: the original threw an ember every tick and timed its sound by the real-time clock. Here the ember is thrown every
 * {@value #EMBER_INTERVAL} ticks (the target's hurt-immunity lets one damage through per 10 ticks anyway) and the sound repeats
 * every {@value #SOUND_INTERVAL} ticks (the original's half second), both on the game's tick counter.
 */
public class NetherHound extends Wolf {
    public static final double RANGE = 7.0;
    public static final int EMBER_INTERVAL = 2;
    public static final int SOUND_INTERVAL = 10;

    public NetherHound(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            breathe();
        }
    }

    /** The creature the hound breathes at, or null. */
    public LivingEntity breathTarget() {
        LivingEntity target = getTarget();
        if (target == null) {
            target = getLastHurtByMob();
        }
        return target != null && target.isAlive() ? target : null;
    }

    /** Whether {@code target} is on the line of the hound's gaze within {@link #RANGE} blocks. */
    public boolean isLookingAt(LivingEntity target) {
        Vec3 eye = getEyePosition();
        Vec3 end = eye.add(getViewVector(1.0F).scale(RANGE));
        AABB box = target.getBoundingBox().inflate(target.getPickRadius());
        return box.contains(eye) || box.clip(eye, end).isPresent();
    }

    private void breathe() {
        LivingEntity target = breathTarget();
        if (target == null || !isLookingAt(target)) {
            return;
        }
        if (tickCount % SOUND_INTERVAL == 0) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.NEUTRAL, 0.33F, 2.0F);
        }
        if (tickCount % EMBER_INTERVAL == 0) {
            level().addFreshEntity(Ember.launch(level(), THSpecies.EMBER.get(), this, getViewVector(1.0F)));
        }
    }
}
