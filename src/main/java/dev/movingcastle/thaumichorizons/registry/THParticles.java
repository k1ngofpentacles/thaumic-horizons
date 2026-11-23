package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.function.Supplier;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, ThaumicHorizons.MODID);

    /** The flash where a creature is jarred (original FXContainment: a 16-frame swirl that shrinks away). */
    public static final Supplier<SimpleParticleType> CONTAINMENT = PARTICLES.register("containment", () -> new SimpleParticleType(true));

    private THParticles() {
    }
}
