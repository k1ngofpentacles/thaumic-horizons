package dev.movingcastle.thaumichorizons.planar.cloud;

import dev.movingcastle.thaumichorizons.registry.THPlanarBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;

/**
 * A lightning bolt of a given length (original {@code EntityLightningBoltFinite}): from a Thundercloud or Animus Cloud down to the first block. Vanilla
 * lightning does the fire and damage; the length is synced so the client draws a bolt that short. An animating bolt turns the block it strikes into a
 * berserk powder golem for 60 seconds, once ({@link CloudControllers#animate}).
 */
public final class CloudBolt extends LightningBolt {
    private static final EntityDataAccessor<Integer> LENGTH = SynchedEntityData.defineId(CloudBolt.class, EntityDataSerializers.INT);

    private boolean animate;
    private boolean done;

    public CloudBolt(EntityType<? extends CloudBolt> type, Level level) {
        super(type, level);
    }

    /** A bolt whose foot is at {@code (x, y, z)} and which reaches {@code length} blocks up. */
    public static CloudBolt create(ServerLevel level, double x, double y, double z, int length, boolean animate) {
        CloudBolt bolt = THPlanarBlocks.CLOUD_BOLT.get().create(level);
        bolt.moveTo(x, y, z);
        bolt.entityData.set(LENGTH, Math.max(1, length));
        bolt.animate = animate;
        return bolt;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LENGTH, 256);
    }

    public int length() {
        return this.entityData.get(LENGTH);
    }

    public boolean animating() {
        return this.animate;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.animate && !this.done && !this.level().isClientSide() && this.level() instanceof ServerLevel server) {
            this.done = true;
            CloudControllers.animate(server, BlockPos.containing(this.getX(), this.getY() - 0.5, this.getZ()));
        }
    }
}
