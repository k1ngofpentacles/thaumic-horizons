package dev.movingcastle.thaumichorizons.focus;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.jar.Jars;
import dev.movingcastle.thaumichorizons.registry.THParticles;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The Containment focus's rules (original {@code ItemFocusContainment} and the decay in {@code EventHandlerEntity}). Progress is kept per
 * player on the server: the first hit on a creature gives {@code 2 + potency / 2}; each further tick on the same creature adds
 * {@code 2 + potency / 3} (whole division); every tick, on or off the creature, takes 1 away. The creature is jarred when the progress
 * exceeds {@code current health x 20}. A cow (10 hp) at potency 0 therefore takes about 10 seconds, and hurting it first helps.
 * <p>
 * The original ran this every tick; Thaumaturge pulses a channelled effect every few ticks (4 to 12, by the spell's complexity), so the
 * ticks since the previous pulse are counted instead and the decay is applied lazily (no listener, no per-tick work): the speed does not
 * depend on the pulse interval.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class Containment {
    /** Creatures this beam cannot take, besides players and golems: bosses and anything tagged. */
    public static final TagKey<EntityType<?>> UNCONTAINABLE = TagKey.create(Registries.ENTITY_TYPE, ThaumicHorizons.id("uncontainable"));
    /** Longest gap between two pulses that still counts as the beam staying on target (the spell pulses every 4 to 12 ticks). */
    static final int CONTINUOUS_TICKS = 12;
    /** Original: the tracking sound at most every 1.2 seconds. */
    private static final int SOUND_GAP = 24;

    private static final Map<UUID, Track> TRACKS = new HashMap<>();

    private Containment() {
    }

    public enum Result {
        /** Not a creature this focus can take (player, golem, boss, dead). */
        REFUSED,
        /** The player has no empty jar or no room for the filled one. */
        NO_JAR,
        /** Progress made, not yet enough. */
        PROGRESS,
        /** The creature was jarred. */
        CAPTURED
    }

    private static final class Track {
        int entityId;
        double progress;
        long last;
        long lastSound = Long.MIN_VALUE / 2;
    }

    /** Whether the beam may take this creature (original: living, not a player, alive, not a boss, not a golem). */
    public static boolean valid(net.minecraft.world.entity.Entity target) {
        return target instanceof LivingEntity living && !(target instanceof Player) && living.isAlive()
                && !(target instanceof EntityThaumaturgeGolem)
                && !target.getType().is(UNCONTAINABLE) && !target.getType().is(Tags.EntityTypes.BOSSES);
    }

    /** Progress now, after the decay since the last pulse (for tests and the FX); 0 when nothing is tracked. */
    public static double progress(Player player) {
        Track t = TRACKS.get(player.getUUID());
        return t == null ? 0.0 : t.progress;
    }

    public static void forget(Player player) {
        TRACKS.remove(player.getUUID());
    }

    /**
     * One pulse of the beam on a creature at game time {@code now} (server).
     *
     * @param potency setting 0 to 3: capture speed
     * @param slow    setting 0 to 2: amplifier {@code slow - 1} of Slowness on the creature while held, 0 for none
     */
    public static Result pulse(ServerPlayer player, LivingEntity target, int potency, int slow, long now) {
        if (!valid(target)) {
            return Result.REFUSED;
        }
        if (!Jars.canJar(player)) {
            return Result.NO_JAR;
        }
        Track t = TRACKS.get(player.getUUID());
        if (t != null) {
            long gap = Math.max(0L, now - t.last);
            if (t.entityId == target.getId() && gap <= CONTINUOUS_TICKS) {
                t.progress += gap * (1 + potency / 3);   // +2 + potency/3 each tick, -1 decay each tick
            } else {
                t.progress -= gap;                        // the beam was away: only the decay ran
                if (t.entityId != target.getId() || t.progress <= 0.0) {
                    t = null;
                }
            }
        }
        if (t == null) {
            t = new Track();
            t.entityId = target.getId();
            t.progress = 2.0 + potency / 2;
            TRACKS.put(player.getUUID(), t);
        }
        t.last = now;
        ServerLevel level = (ServerLevel) target.level();
        if (slow > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, slow - 1));
        }
        if (t.progress > target.getHealth() * 20.0F) {
            TRACKS.remove(player.getUUID());
            double x = target.getX(), y = target.getY(0.5), z = target.getZ();
            if (Jars.capture(player, target) == null) {
                return Result.NO_JAR;
            }
            level.sendParticles(THParticles.CONTAINMENT.get(), x, y, z, 1, 0.0, 0.0, 0.0, 0.0);
            level.playSound(null, x, y, z, TTSounds.CRAFTFAIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            return Result.CAPTURED;
        }
        // collapse particles drawn in toward the creature, denser as the capture nears
        float share = (float) (t.progress / (target.getHealth() * 20.0F));
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, target.getX(), target.getY(0.5), target.getZ(),
                1 + (int) (share * 6.0F), target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.02);
        if (now - t.lastSound >= SOUND_GAP) {
            t.lastSound = now;
            level.playSound(null, target.getX(), target.getY(), target.getZ(), TTSounds.JACOBS.get(), SoundSource.PLAYERS, 0.3F, 1.0F);
        }
        return Result.PROGRESS;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TRACKS.remove(event.getEntity().getUUID());
    }
}
