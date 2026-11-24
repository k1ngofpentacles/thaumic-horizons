package dev.movingcastle.thaumichorizons.planar.entity;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * The Meat Slime (original {@code EntityMeatSlime extends EntitySlime}): a slime with red dust for its landing particles and no drops (its original
 * {@code getDropItem} returned air). Size, health, attack, jumping and the split into two to four smaller slimes on death are the vanilla slime's;
 * the split makes the dying slime's own type, so the pieces are Meat Slimes too.
 */
public class MeatSlime extends Slime {
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.78F, 0.1F, 0.14F), 1.0F);

    public MeatSlime(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return DUST;
    }
}
