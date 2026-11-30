package dev.movingcastle.thaumichorizons.planar.entity;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * The Med Slime (original {@code EntityMedSlime extends EntitySlime}): snow-shovel particles, no drops, and a healer. Touched by a hurt player in line of sight
 * and closer than 0.6 x size, it heals the player size + 1, plays the attack sound, shows a harmless explosion (power 0, no blocks, no fire) and is removed
 * (the original's {@code setDead} at full health: no split).
 */
public class MedSlime extends Slime {
    public MedSlime(EntityType<? extends Slime> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return ParticleTypes.ITEM_SNOWBALL;
    }

    @Override
    public void playerTouch(Player player) {
        if (this.level().isClientSide || !this.isAlive() || player.getHealth() >= player.getMaxHealth()) {
            return;
        }
        int size = this.getSize();
        double reach = 0.6 * size;
        if (this.hasLineOfSight(player) && this.distanceToSqr(player) < reach * reach) {
            player.heal(size + 1);
            // the original's "mob.attack" is mapped to the vanilla strong attack sound (UNVERIFIED mapping, see the notes)
            this.playSound(SoundEvents.SLIME_ATTACK, 1.0F, (this.random.nextFloat() - this.random.nextFloat()) * 0.2F + 1.0F);
            this.level().explode(null, this.getX(), this.getY() + this.getBbHeight() / 2.0F, this.getZ(), 0.0F, Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }
}
