package dev.movingcastle.thaumichorizons.planar.entity;

import com.leclowndu93150.thaumaturge.content.effect.Effects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Volt Slime (original {@code EntityVoltSlime extends EntitySlime}): magic-crit landing particles, no drops, and it "damages its attacker by thunder":
 * every 2 ticks while its last attacker is set and alive the attacker takes 0.5 magic damage, an arc (colour 0.2/0.8/0.8, width 1.0) joins the two bodies'
 * middles and the host zap plays at pitch 1 +- 0.2 (original {@code EventHandlerEntity} 439-462, there a global living-update event; here the slime's own tick).
 */
public class VoltSlime extends Slime {
    private static final float DAMAGE = 0.5F;
    /** Original colour 0.2 / 0.8 / 0.8 as RGB. */
    private static final int ARC_COLOUR = (51 << 16) | (204 << 8) | 204;

    public VoltSlime(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.ENCHANTED_HIT;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel server && this.isAlive() && this.tickCount % 2 == 0) {
            LivingEntity attacker = this.getLastHurtByMob();
            if (attacker != null && attacker.isAlive()) {
                attacker.hurt(this.damageSources().magic(), DAMAGE);
                Vec3 from = this.position().add(0.0, this.getBbHeight() / 2.0F, 0.0);
                Vec3 to = attacker.position().add(0.0, attacker.getBbHeight() / 2.0F, 0.0);
                Effects.arcBolt(server, from).to(to).color(ARC_COLOUR).width(1.0F).send();
                server.playSound(null, this.getX(), this.getY(), this.getZ(), TTSounds.ZAP.get(), SoundSource.HOSTILE, 1.0F,
                        1.0F + (this.random.nextFloat() - this.random.nextFloat()) * 0.2F);
            }
        }
    }
}
