package dev.movingcastle.thaumichorizons.species;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code EntityEndersteed}: a horse with an Enderheart's heart. Its rider controls it by blinking, not jumping: when the
 * jump bar is released it teleports forward by {@code power / 7} blocks (power 0-100, so up to 14), through solid objects, to
 * the first free standing place from three blocks below to one above its own height. The rider comes with it.
 *
 * <p>Bonuses (applied once, as attribute modifiers that are saved with it): +10% speed, +25% jump strength, +4 maximum health.
 * Bug fix: the original's health modifier was a multiplier of +4, so it had about five times a horse's health; here it is +4.
 * Replaces the vanilla jump (the jump bar still charges, but its release blinks instead).
 */
public class Endersteed extends Horse {
    public static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "endersteed_speed");
    public static final ResourceLocation JUMP_ID = ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "endersteed_jump");
    public static final ResourceLocation HEALTH_ID = ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "endersteed_health");
    public static final double SPEED_BONUS = 0.1;
    public static final double JUMP_BONUS = 0.25;
    public static final double HEALTH_BONUS = 4.0;
    public static final double MAX_BLINK = 14.0;

    public Endersteed(EntityType<? extends Horse> type, Level level) {
        super(type, level);
    }

    /** The three bonuses; safe to call again (a modifier already on the horse, e.g. carried from an Endersteed, is not doubled). */
    public void applyBonuses() {
        add(getAttribute(Attributes.MOVEMENT_SPEED), new AttributeModifier(SPEED_ID, SPEED_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        add(getAttribute(Attributes.JUMP_STRENGTH), new AttributeModifier(JUMP_ID, JUMP_BONUS, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        add(getAttribute(Attributes.MAX_HEALTH), new AttributeModifier(HEALTH_ID, HEALTH_BONUS, AttributeModifier.Operation.ADD_VALUE));
    }

    private static void add(@Nullable AttributeInstance instance, AttributeModifier modifier) {
        if (instance != null && !instance.hasModifier(modifier.id())) {
            instance.addPermanentModifier(modifier);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // a horse rebuilt by an infusion arrives here without the modifiers (a creative-egg Endersteed has them from finalizeSpawn)
        applyBonuses();
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        applyBonuses();
        setHealth(getMaxHealth());
        return out;
    }

    // ------------------------------------------------------------------ the blink

    /** The blink distance of a jump-bar release of {@code power} (0-100). */
    public static double blinkBlocks(int power) {
        return Math.min(MAX_BLINK, Math.max(0, power) / 7.0);
    }

    /** The client reports a release here too; the vanilla jump is replaced, so nothing is charged. */
    @Override
    public void onPlayerJump(int power) {
    }

    /** The server is told the power of a release (only for a saddled horse with a rider). */
    @Override
    public void handleStartJump(int power) {
        if (!level().isClientSide && getControllingPassenger() != null) {
            onJumpRelease(power);
        }
    }

    /** What a jump-bar release does: the Endersteed blinks. */
    public void onJumpRelease(int power) {
        blink(blinkBlocks(power));
    }

    /** Blinks {@code blocks} forward along the horse's facing; false when there is no free place there. */
    public boolean blink(double blocks) {
        float yaw = getYRot() * Mth.DEG_TO_RAD;
        return teleportNear(getX() - Mth.sin(yaw) * blocks, getY(), getZ() + Mth.cos(yaw) * blocks);
    }

    /** The first free standing place from three blocks below to one above {@code y}, in the column {@code x, z}; null if none. */
    @Nullable
    public Vec3 findStandingPlace(double x, double y, double z) {
        Level level = level();
        for (int dy = -3; dy <= 1; dy++) {
            double py = Math.floor(y) + dy;
            BlockPos below = BlockPos.containing(x, py - 1.0, z);
            if (!level.hasChunkAt(below) || !level.getBlockState(below).blocksMotion()) {
                continue;
            }
            AABB box = getDimensions(getPose()).makeBoundingBox(x, py, z);
            // room for the rider too
            AABB tall = box.expandTowards(0.0, 1.2, 0.0);
            if (level.noCollision(this, tall) && !level.containsAnyLiquid(box)) {
                return new Vec3(x, py, z);
            }
        }
        return null;
    }

    protected boolean teleportNear(double x, double y, double z) {
        Vec3 spot = findStandingPlace(x, y, z);
        if (spot == null) {
            return false;
        }
        EntityTeleportEvent.EnderEntity event = EventHooks.onEnderTeleport(this, spot.x, spot.y, spot.z);
        if (event.isCanceled()) {
            return false;
        }
        Vec3 from = position();
        Vec3 to = new Vec3(event.getTargetX(), event.getTargetY(), event.getTargetZ());
        if (level() instanceof ServerLevel server) {
            for (int i = 0; i < 128; i++) {
                double t = i / 127.0;
                server.sendParticles(ParticleTypes.PORTAL, Mth.lerp(t, from.x, to.x) + (random.nextDouble() - 0.5) * getBbWidth(),
                        Mth.lerp(t, from.y, to.y) + random.nextDouble() * getBbHeight(), Mth.lerp(t, from.z, to.z) + (random.nextDouble() - 0.5) * getBbWidth(),
                        1, 0.0, 0.0, 0.0, 0.0);
            }
            server.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        teleportTo(to.x, to.y, to.z);
        fallDistance = 0.0F;
        level().playSound(null, to.x, to.y, to.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (getControllingPassenger() instanceof ServerPlayer player) {
            player.connection.send(new ClientboundMoveVehiclePacket(this));
        }
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ParticleTypes.PORTAL, getRandomX(0.5), getRandomY() - 0.25, getRandomZ(0.5), (random.nextDouble() - 0.5) * 2.0,
                        -random.nextDouble(), (random.nextDouble() - 0.5) * 2.0);
            }
        }
    }

    /** The rider of this horse as a living entity, if any. */
    @Nullable
    public LivingEntity rider() {
        return getControllingPassenger();
    }
}
