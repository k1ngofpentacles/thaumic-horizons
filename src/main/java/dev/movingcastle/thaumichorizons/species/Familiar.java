package dev.movingcastle.thaumichorizons.species;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntityFamiliar}: a cat that traps the aura's vis. Every 10 ticks it adds 1 centivis of each primal with room to
 * the wand of every player within 5 blocks (see {@link WandCharging}); familiars near one another charge additively. It has the
 * cat's ordinary behaviour otherwise. Wears a witch's hat (client layer) and now and then throws a sparkle.
 */
public class Familiar extends InfusedCat {
    public static final int INTERVAL = 10;

    public Familiar(EntityType<? extends Cat> type, Level level) {
        super(type, level);
    }

    @Override
    public void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % INTERVAL == 0) {
            WandCharging.pulse(this);
        }
    }

    /** Sparkles: the original drew one with 3% chance per rendered frame (about two a second); ten percent a tick is the same rate. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide && random.nextFloat() < 0.10F) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            level().addParticle(ParticleTypes.END_ROD, getX() + getBbWidth() * Math.cos(angle) * 0.5, getY() + getBbHeight() * (random.nextFloat() - 0.1F) * 1.2,
                    getZ() + getBbWidth() * Math.sin(angle) * 0.5, 0.0, 0.01, 0.0);
        }
    }
}
