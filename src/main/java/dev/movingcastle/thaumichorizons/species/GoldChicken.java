package dev.movingcastle.thaumichorizons.species;

import dev.movingcastle.thaumichorizons.registry.THSpecies;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntityGoldChicken}: no ordinary eggs; a Golden Egg every 8000-15999 ticks (6.7-13.3 min), adult only and not
 * as a chicken jockey; gold sparkles drift around it (client). The original drew a sparkle with 5% chance per rendered frame, so
 * its rate followed the frame rate; here it is 15% per tick, about the 3 a second a 60 fps client saw.
 */
public class GoldChicken extends Chicken {
    public int egg;

    public GoldChicken(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
        egg = 8000 + random.nextInt(8000);
    }

    @Override
    public void aiStep() {
        eggTime = Integer.MAX_VALUE;
        super.aiStep();
        eggTime = Integer.MAX_VALUE;
        if (!level().isClientSide && isAlive() && !isBaby() && !isChickenJockey() && --egg <= 0) {
            playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
            spawnAtLocation(THSpecies.GOLDEN_EGG.get());
            egg = 8000 + random.nextInt(8000);
        }
        if (level().isClientSide && isAlive() && random.nextFloat() < 0.15F) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double r = getBbWidth();
            level().addParticle(ParticleTypes.WAX_ON, getX() + Math.cos(angle) * r, getY() + random.nextDouble() * 1.2 * getBbHeight(),
                    getZ() + Math.sin(angle) * r, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("egg", egg);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("egg")) {
            egg = tag.getInt("egg");
        }
    }
}
