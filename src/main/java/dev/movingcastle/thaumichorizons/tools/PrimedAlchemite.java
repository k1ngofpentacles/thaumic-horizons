package dev.movingcastle.thaumichorizons.tools;

import com.leclowndu93150.thaumaturge.api.damagesource.TTDamageSources;
import dev.movingcastle.thaumichorizons.registry.THTools;
import javax.annotation.Nullable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;

/**
 * The lit alchemite (original {@code EntityAlchemitePrimed}): a {@link PrimedTnt} with the same toss, fuse of 80 ticks, gravity and
 * bounce, drawn with the alchemite block. At fuse 0 it explodes with radius 5 through {@link AlchemiteExplosions}: no fire, the
 * Thaumaturge dissolve damage source, and the block/victim conversion into crystals.
 */
public class PrimedAlchemite extends PrimedTnt {
    private final AlchemiteExplosions.Calculator calculator = new AlchemiteExplosions.Calculator();
    @Nullable
    private LivingEntity igniter;

    public PrimedAlchemite(EntityType<? extends PrimedAlchemite> type, Level level) {
        super(type, level);
        this.setBlockState(THTools.ALCHEMITE.get().defaultBlockState());
    }

    public PrimedAlchemite(Level level, double x, double y, double z, @Nullable LivingEntity igniter) {
        this(THTools.PRIMED_ALCHEMITE.get(), level);
        this.setPos(x, y, z);
        double r = level.random.nextDouble() * (float) (Math.PI * 2);
        this.setDeltaMovement(-Math.sin(r) * 0.02, 0.2F, -Math.cos(r) * 0.02);
        this.setFuse(80);
        this.xo = x;
        this.yo = y;
        this.zo = z;
        this.igniter = igniter;
    }

    public AlchemiteExplosions.Calculator calculator() {
        return this.calculator;
    }

    @Nullable
    @Override
    public LivingEntity getOwner() {
        return this.igniter;
    }

    @Override
    protected void explode() {
        this.level().explode(this, TTDamageSources.dissolve(this.level()), this.calculator, this.getX(), this.getY(0.0625), this.getZ(),
                AlchemiteExplosions.RADIUS, false, Level.ExplosionInteraction.TNT);
    }
}
