package dev.movingcastle.thaumichorizons.species;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntityLunarWolf}: a wolf that draws vis from the moon. At night, every {@code 7 - 4 * moonlight} ticks (3 at
 * the full moon, 4, 5, 6, 7 at the new moon) it adds 1 centivis of each primal to the wand of every player within 5 blocks
 * (see {@link WandCharging}): up to 6.7 centivis a second at the full moon, 2.9 at the new. No taming is needed, and a wild wolf
 * matches the recipe. A glowing moon sprite hangs over it at night (client).
 */
public class LunarWolf extends Wolf {
    public LunarWolf(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    /** Night here means the overworld-style night: not day, in a dimension whose time runs. */
    public static boolean isNight(Level level) {
        return !level.dimensionType().hasFixedTime() && !level.isDay();
    }

    /** The pulse interval for a moon of brightness {@code moon} (1.0 full .. 0.0 new), in ticks: 3, 4, 5, 6, 7. */
    public static int interval(float moon) {
        return (int) (7.0F - moon * 4.0F);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        moonTick(isNight(level()), level().getMoonBrightness());
    }

    /** One server step of the moon pulse (split out so the night and the moon can be given); returns the wands charged. */
    public int moonTick(boolean night, float moon) {
        return night && tickCount % interval(moon) == 0 ? WandCharging.pulse(this) : 0;
    }
}
