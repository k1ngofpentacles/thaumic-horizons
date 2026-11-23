package dev.movingcastle.thaumichorizons.species;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.Level;

/**
 * The three feline infusions (Guardian Panther, Gravekeeper, Familiar) extend {@link Cat}: a 1.21 ocelot is no longer tameable,
 * and the original's cat line was its tameable ocelot. As in the original the three are always "tamed" (the flag is forced on),
 * though the owner is whatever the cat already had: a wild cat becomes an owner-less tame one that follows nobody and cannot be
 * told to sit. A tame cat never runs from players, so the wary-of-players goal is never added.
 */
public abstract class InfusedCat extends Cat {
    protected InfusedCat(EntityType<? extends Cat> type, Level level) {
        super(type, level);
    }

    @Override
    public boolean isTame() {
        return true;
    }

    /** Called from the Cat constructor: a tame cat has no wary-of-players goal to add. */
    @Override
    protected void reassessTameGoals() {
    }
}
