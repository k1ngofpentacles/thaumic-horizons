package dev.movingcastle.thaumichorizons.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Sky and fog of the pocket dimension (original {@code WorldProviderPocketPlane}): no sky, no sunrise, a constant dark indigo fog of
 * (0.02734375, 0.01171875, 0.16015625). The light table (a floor of 0.3), the fixed time and the missing skylight are in the dimension type.
 */
public final class PlaneEffects extends DimensionSpecialEffects {
    private static final Vec3 FOG = new Vec3(0.02734375, 0.01171875, 0.16015625);

    public PlaneEffects() {
        super(Float.NaN, false, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 fogColor, float brightness) {
        return FOG;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }
}
