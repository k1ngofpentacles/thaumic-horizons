package dev.movingcastle.thaumichorizons.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** The jarring flash (original FXContainment): 40 ticks, a 16-frame swirl that shrinks by a seventh each tick. */
public final class ContainmentParticle extends TextureSheetParticle {
    private final SpriteSet sprites;

    private ContainmentParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        this.sprites = sprites;
        this.lifetime = 40;
        this.quadSize = 1.5F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.alpha = 0.85F;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        this.quadSize /= 1.15F;
        this.alpha = Math.max(0.0F, this.alpha - 0.02F);
        this.setSprite(this.sprites.get((this.age * 16 / 40) % 16, 16));
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    public static final class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new ContainmentParticle(level, x, y, z, this.sprites);
        }
    }
}
