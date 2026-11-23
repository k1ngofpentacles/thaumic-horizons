package dev.movingcastle.thaumichorizons.species;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * Original {@code EntitySeawolf}: a wolf that does not mind water. It paths through water as through air, never drowns (its air
 * is topped up to 300 every tick while it is wet) and gets an extra 0.025 of forward thrust in the water. Everything else is the
 * ordinary wolf (taming, sitting, the attack of a tame wolf).
 */
public class Seawolf extends Wolf {
    public static final float THRUST = 0.025F;
    public static final int AIR = 300;

    public Seawolf(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        if (getNavigation() instanceof GroundPathNavigation ground) {
            ground.setCanFloat(true);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isInWater()) {
            moveRelative(THRUST, new Vec3(0.0, 0.0, 1.0));
            setAirSupply(AIR);
        }
    }
}
