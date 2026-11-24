package dev.movingcastle.thaumichorizons.planar.craft;

import com.leclowndu93150.thaumaturge.registry.TTEntities;
import dev.movingcastle.thaumichorizons.golem.EntityPowderGolem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.ChatFormatting;
import net.minecraft.world.entity.Mob;

/**
 * The voidling's slow turn (original {@code EntityGolemTH}, void branch): every 10 ticks it rolls 1 in 500 (about 250 seconds a step) and
 * advances a counter. Steps 0, 1 and 2 whisper a warning to the owner; at step 3 the golem bursts and an Eldritch Guardian with a 32-block
 * home stands in its place.
 */
public final class Voidling {
    public static final int INTERVAL = 10;
    public static final int ONE_IN = 500;
    /** The counter value at which the golem turns. */
    public static final int TURN = 3;
    public static final int GUARDIAN_HOME = 32;
    /** The distance from its owner at which a voidling starts following (original: re-homes on the owner with radius 16; host golems use 10). */
    public static final float FOLLOW_DISTANCE = 16.0F;

    private Voidling() {
    }

    /** Pure: the counter after one tick. {@code roll} is {@code nextInt(ONE_IN)}; a step happens on the 10-tick beat with a roll of 0. */
    public static int advance(int count, int age, int roll) {
        return age % INTERVAL == 0 && roll == 0 ? count + 1 : count;
    }

    /** The warning key of a counter value 0 to 2 that is about to be passed (the original's golemWarning1 to 3). */
    public static String warningKey(int countBefore) {
        return "message.thaumichorizons.golem_warning_" + (countBefore + 1);
    }

    /** Tells the owner, if online, the warning for the step just taken ({@code countBefore} is the value before it). */
    public static void warn(ServerLevel level, EntityPowderGolem golem, int countBefore) {
        if (golem.getOwnerUUID() == null || !(level.getPlayerByUUID(golem.getOwnerUUID()) instanceof ServerPlayer owner)) {
            return;
        }
        Component text = Component.translatable(warningKey(countBefore));
        text = ((net.minecraft.network.chat.MutableComponent) text).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
        owner.sendSystemMessage(text);
    }

    /** The turn: a burst, the golem gone, an Eldritch Guardian in its place with a 32-block home. Returns the guardian (null if it could not be made). */
    public static Mob turn(ServerLevel level, EntityPowderGolem golem) {
        double x = golem.getX();
        double y = golem.getY();
        double z = golem.getZ();
        level.sendParticles(ParticleTypes.PORTAL, x, y + 0.9, z, 40, 0.3, 0.5, 0.3, 0.8);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y + 0.9, z, 12, 0.3, 0.4, 0.3, 0.02);
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.6F, 1.5F);
        Mob guardian = TTEntities.ELDRITCH_GUARDIAN.get().create(level);
        if (guardian != null) {
            guardian.moveTo(x, y, z, golem.getYRot(), 0.0F);
            guardian.restrictTo(golem.blockPosition(), GUARDIAN_HOME);
            level.addFreshEntity(guardian);
        }
        golem.discard();
        return guardian;
    }
}
