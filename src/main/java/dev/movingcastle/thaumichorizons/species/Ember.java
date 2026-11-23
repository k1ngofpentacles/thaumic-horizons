package dev.movingcastle.thaumichorizons.species;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Nether Hound's jet of fire, one ember at a time (the original used Thaumcraft's ember: it has no counterpart in Thaumaturge).
 * Flies straight at speed 1.0, no gravity, slowing by 5% a tick (a third of its speed is lost each tick on the ground), and goes
 * out after 20 ticks. On a creature that is not fire-proof: 1 damage and 4 seconds of fire. On a block: a 2.5% chance to set fire
 * to the air cell it struck.
 */
public class Ember extends ThrowableProjectile {
    public static final int LIFE = 20;
    public static final float DAMAGE = 1.0F;
    public static final int FIRE_SECONDS = 4;
    public static final float FIRE_CHANCE = 0.025F;

    public Ember(EntityType<? extends Ember> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        // super.tick applied 0.99 (0.8 in water); the ember's own drag is 0.95 (0.66 on the ground)
        float want = onGround() ? 0.66F : 0.95F;
        setDeltaMovement(getDeltaMovement().scale(want / 0.99F));
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0.0, 0.0, 0.0);
        } else if (tickCount >= LIFE) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        Entity target = hit.getEntity();
        if (level().isClientSide || target == getOwner() || target.fireImmune()) {
            return;
        }
        if (target.hurt(damageSources().mobProjectile(this, getOwner() instanceof net.minecraft.world.entity.LivingEntity l ? l : null), DAMAGE)) {
            target.igniteForSeconds(FIRE_SECONDS);
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!level().isClientSide && random.nextFloat() < FIRE_CHANCE) {
            BlockPos at = hit.getBlockPos().relative(hit.getDirection());
            if (level().getBlockState(at).isAir() && Blocks.FIRE.defaultBlockState().canSurvive(level(), at)) {
                level().setBlockAndUpdate(at, Blocks.FIRE.defaultBlockState());
            }
        }
    }

    @Override
    protected void onHit(net.minecraft.world.phys.HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) {
            discard();
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    /** Where an ember starts and which way it goes: from {@code owner}'s mouth along {@code direction}. */
    public static Ember launch(Level level, EntityType<Ember> type, net.minecraft.world.entity.LivingEntity owner, Vec3 direction) {
        Ember ember = new Ember(type, level);
        ember.setOwner(owner);
        Vec3 start = owner.getEyePosition().add(direction.scale(0.4)).add(0.0, -0.2, 0.0);
        ember.setPos(start.x, start.y, start.z);
        ember.shoot(direction.x, direction.y, direction.z, 1.0F, 8.0F);
        return ember;
    }
}
