package dev.movingcastle.thaumichorizons.boat;

import dev.movingcastle.thaumichorizons.registry.THLens;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * The Thaumium Boat (original {@code EntityBoatThaumium}): 1.43 times vanilla speed, fire immune, floats on lava as on water, puts out
 * and fire-protects its riders (Fire Resistance refreshed every five ticks) and its drop cannot burn.
 */
public class ThaumiumBoat extends GreatwoodBoat {
    public static final double SPEED = 0.50 / 0.35;

    public ThaumiumBoat(EntityType<? extends Boat> type, Level level) {
        super(type, level);
    }

    @Override
    public double speedFactor() {
        return SPEED;
    }

    @Override
    public Item getDropItem() {
        return THLens.THAUMIUM_BOAT_ITEM.get();
    }

    @Override
    public boolean canBoatInFluid(FluidState state) {
        return state.is(FluidTags.LAVA) || super.canBoatInFluid(state);
    }

    @Override
    public boolean canBoatInFluid(FluidType type) {
        return type == NeoForgeMod.LAVA_TYPE.value() || super.canBoatInFluid(type);
    }

    @Override
    public void tick() {
        super.tick();
        this.clearFire();
        for (Entity rider : this.getPassengers()) {
            rider.clearFire();
            if (!this.level().isClientSide() && this.tickCount % 5 == 0 && rider instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 10, 0, true, false, false));
            }
        }
        if (this.level().isClientSide() && this.isInLava() && this.random.nextInt(5) == 0) {
            this.level().addParticle(ParticleTypes.LARGE_SMOKE, this.getX() + (this.random.nextDouble() - 0.5) * 1.2, this.getY() + 0.4,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 1.2, 0.0, 0.02, 0.0);
        }
    }

    @Override
    public ItemEntity spawnAtLocation(ItemStack stack, float yOffset) {
        ItemEntity drop = super.spawnAtLocation(stack, yOffset);
        if (drop != null) {
            drop.setInvulnerable(true);
        }
        return drop;
    }
}
