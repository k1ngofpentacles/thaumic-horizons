package dev.movingcastle.thaumichorizons.golem;

import com.leclowndu93150.thaumaturge.content.golem.ai.GolemSpaceNavigation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;

/**
 * The only class that links the host's {@code GolemSpaceNavigation}. Call it only when {@link SpaceNavigationGuard#available()}
 * is true: the JVM loads this class, and with it the host class, on its first call.
 */
final class SpaceNavigationLink {
    private SpaceNavigationLink() {
    }

    /** The host's ship-deck wrapper around {@code inner}. */
    static PathNavigation wrap(Mob mob, Level level, GroundPathNavigation inner) {
        return new GolemSpaceNavigation(mob, level, inner, false);
    }

    /** Whether {@code navigation} is the wrapper and is still working out a route over a ship. */
    static boolean searching(PathNavigation navigation) {
        return navigation instanceof GolemSpaceNavigation spaces && (spaces.hasPendingSearch() || spaces.hasReadySearch());
    }
}
