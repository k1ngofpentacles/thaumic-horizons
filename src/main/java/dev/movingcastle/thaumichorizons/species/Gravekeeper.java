package dev.movingcastle.thaumichorizons.species;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Original {@code EntityGravekeeper}: a cat whose glow burns the undead near it and that hunts them down. Every undead creature
 * (the {@code minecraft:undead} entity tag, so modded undead that join it are included) within 5 blocks of it is set alight for a
 * second, and a thread of light is drawn to it. Its own bite does nothing to the undead (the aura does the work) and 2 damage to
 * anything else. Its targets are every undead creature in range, sight not needed.
 *
 * <p>Bug fix: the original removed the wrong AI task in its constructor (the leap, by index). It meant to stop the cat idling on
 * blocks so it would go hunting, so here the sit-on-block goal is the one removed and the leap stays.
 * Timing: the aura is refreshed every 5 ticks instead of every tick (a one-second fire, so the burning is unbroken).
 */
public class Gravekeeper extends InfusedCat {
    public static final double RANGE = 5.0;
    public static final int FIRE_TICKS = 20;
    public static final int AURA_INTERVAL = 5;
    public static final double BITE = 2.0;
    private static final DustParticleOptions BEAM = new DustParticleOptions(new Vector3f(1.0F, 0.96F, 0.77F), 1.0F);

    public Gravekeeper(EntityType<? extends Cat> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Cat.createAttributes().add(Attributes.ATTACK_DAMAGE, BITE);
    }

    public static boolean isUndead(LivingEntity entity) {
        return entity.getType().is(EntityTypeTags.UNDEAD);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.getAvailableGoals().removeIf(wrapped -> wrapped.getGoal() instanceof CatSitOnBlockGoal);
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, false, false, Gravekeeper::isUndead));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (target instanceof LivingEntity living && isUndead(living)) {
            return true;
        }
        return super.doHurtTarget(target);
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % AURA_INTERVAL == 0 && level() instanceof ServerLevel server) {
            burn(server);
        }
    }

    private void burn(ServerLevel server) {
        Vec3 from = position().add(0.0, getBbHeight() / 2.0, 0.0);
        for (LivingEntity undead : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RANGE), Gravekeeper::isUndead)) {
            if (undead == this) {
                continue;
            }
            undead.setRemainingFireTicks(Math.max(undead.getRemainingFireTicks(), FIRE_TICKS));
            Vec3 to = undead.position().add(0.0, undead.getBbHeight() / 2.0, 0.0);
            Vec3 step = to.subtract(from).scale(0.2);
            for (int i = 1; i <= 4; i++) {
                Vec3 p = from.add(step.scale(i));
                server.sendParticles(BEAM, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }
}
