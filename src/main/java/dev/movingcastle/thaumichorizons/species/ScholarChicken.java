package dev.movingcastle.thaumichorizons.species;

import dev.movingcastle.thaumichorizons.registry.THSpecies;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntityScholarChicken}: no ordinary eggs; instead a Tenebrous (ink) Egg every 6000-11999 ticks (5-10 min) and
 * a feather every 4000-7999 ticks (3.3-6.7 min), each with the egg plop. Adult only, and not while a chicken jockey. Two
 * independent timers, saved as {@code egg} and {@code feather}.
 */
public class ScholarChicken extends Chicken {
    public int egg;
    public int feather;

    public ScholarChicken(EntityType<? extends Chicken> type, Level level) {
        super(type, level);
        egg = 6000 + random.nextInt(6000);
        feather = 4000 + random.nextInt(4000);
    }

    @Override
    public void aiStep() {
        eggTime = Integer.MAX_VALUE;
        super.aiStep();
        eggTime = Integer.MAX_VALUE;
        if (!level().isClientSide && isAlive() && !isBaby() && !isChickenJockey()) {
            if (--egg <= 0) {
                playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
                spawnAtLocation(THSpecies.TENEBROUS_EGG.get());
                egg = 6000 + random.nextInt(6000);
            }
            if (--feather <= 0) {
                playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
                spawnAtLocation(Items.FEATHER);
                feather = 4000 + random.nextInt(4000);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("egg", egg);
        tag.putInt("feather", feather);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("egg")) {
            egg = tag.getInt("egg");
        }
        if (tag.contains("feather")) {
            feather = tag.getInt("feather");
        }
    }
}
