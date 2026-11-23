package dev.movingcastle.thaumichorizons.species;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntityChromaticSheep}: the fleece cycles through the sixteen colours, one step every 30 ticks (1.5 s), also
 * while sheared (the colour a shearing takes is the one showing). Everything else is vanilla; it breeds a plain sheep.
 */
public class ChromaticSheep extends Sheep {
    /** Ticks between colour steps. */
    public static final int STEP_TICKS = 30;

    public ChromaticSheep(EntityType<? extends Sheep> type, Level level) {
        super(type, level);
    }

    @Override
    public void aiStep() {
        if (!level().isClientSide && tickCount % STEP_TICKS == 0) {
            setColor(DyeColor.byId((getColor().getId() + 1) % 16));
        }
        super.aiStep();
    }
}
