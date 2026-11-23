package dev.movingcastle.thaumichorizons.species;

import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntitySelfShearingSheep}: every 100 ticks (5 s) while it carries wool it shears itself (1-3 wool of its colour,
 * the vanilla shearing drop); the wool regrows by eating grass as for any sheep. Deviation (bug fix): a lamb is not sheared.
 */
public class SelfShearingSheep extends Sheep {
    public static final int SHEAR_TICKS = 100;

    public SelfShearingSheep(EntityType<? extends Sheep> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tickCount % SHEAR_TICKS == 0 && readyForShearing()) {
            shear(SoundSource.NEUTRAL);
        }
    }
}
