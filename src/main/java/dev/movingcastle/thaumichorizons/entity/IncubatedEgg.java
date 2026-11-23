package dev.movingcastle.thaumichorizons.entity;

import dev.movingcastle.thaumichorizons.registry.THEntities;
import dev.movingcastle.thaumichorizons.registry.THItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The thrown Incubated Egg (original {@code EntityEggIncubated}): deals no damage, and on impact a baby chicken
 * (age -24000) appears at the impact point with a puff of eight particles. Always hatches, never four chicks.
 */
public class IncubatedEgg extends ThrowableItemProjectile {
    public IncubatedEgg(EntityType<? extends IncubatedEgg> type, Level level) {
        super(type, level);
    }

    public IncubatedEgg(Level level, LivingEntity owner) {
        super(THEntities.INCUBATED_EGG.get(), owner, level);
    }

    public IncubatedEgg(Level level, double x, double y, double z) {
        super(THEntities.INCUBATED_EGG.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return THItems.EGG_INCUBATED.get();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            ItemParticleOption puff = new ItemParticleOption(ParticleTypes.ITEM, getItem());
            for (int i = 0; i < 8; i++) {
                level().addParticle(puff, getX(), getY(), getZ(), (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08,
                        (random.nextFloat() - 0.5) * 0.08);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        result.getEntity().hurt(damageSources().thrown(this, getOwner()), 0.0F);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            hatch();
            level().broadcastEntityEvent(this, (byte) 3);
            discard();
        }
    }

    /** Spawns the baby chicken at the impact point (the egg's own position). */
    public Chicken hatch() {
        Chicken chick = net.minecraft.world.entity.EntityType.CHICKEN.create(level());
        if (chick != null) {
            chick.setAge(-24000);
            chick.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
            level().addFreshEntity(chick);
        }
        return chick;
    }
}
