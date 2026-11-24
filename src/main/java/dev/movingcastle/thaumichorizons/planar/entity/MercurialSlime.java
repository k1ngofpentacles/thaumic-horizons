package dev.movingcastle.thaumichorizons.planar.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.Level;

/** The Mercurial Slime (original {@code EntityMercurialSlime extends EntitySlime}): a slime with snow-shovel particles and no drops; everything else is vanilla. */
public class MercurialSlime extends Slime {
    public MercurialSlime(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.ITEM_SNOWBALL;
    }
}
