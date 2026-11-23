package dev.movingcastle.thaumichorizons.boat;

import dev.movingcastle.thaumichorizons.registry.THLens;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Greatwood Boat (original {@code EntityBoatGreatwood}): a vanilla boat that is about 1.29 times as fast (original top speed 0.45
 * against 0.35) and, like every 1.21 boat, does not break on impact. Speed is a factor on the boat's own movement step, which is where
 * the vanilla acceleration constants cannot be reached.
 */
public class GreatwoodBoat extends Boat {
    public static final double SPEED = 0.45 / 0.35;

    public GreatwoodBoat(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    public double speedFactor() {
        return SPEED;
    }

    @Override
    public Item getDropItem() {
        return THLens.GREATWOOD_BOAT_ITEM.get();
    }

    @Override
    public void move(MoverType type, Vec3 movement) {
        super.move(type, type == MoverType.SELF ? new Vec3(movement.x * this.speedFactor(), movement.y, movement.z * this.speedFactor()) : movement);
    }
}
