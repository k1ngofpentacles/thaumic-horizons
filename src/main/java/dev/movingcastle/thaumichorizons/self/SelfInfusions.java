package dev.movingcastle.thaumichorizons.self;

import com.leclowndu93150.thaumaturge.api.damagesource.TTDamageTypes;
import com.leclowndu93150.thaumaturge.api.warp.IPlayerWarp;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.network.SelfSyncPayload;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The self-infusions of a player (H4; original {@code EventHandlerEntity} player branches). Ids 1..10 as the original: 1 quicksilver
 * limbs, 2 morphic fingers, 3 awakened blood, 4 diamondflesh, 5 silverwood heart, 6 synthskin, 7 amphibious breath, 8 warped tumor,
 * 9 spider climb, 10 chameleon skin. They are stored in the {@link SelfData} attachment, which death does not copy: an ordinary death
 * returns the tumor's warp and loses them; the Soul Beacon rebirth hands them over from the vat ({@link #rebirth}).
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class SelfInfusions {
    public static final int QUICKSILVER = 1;
    public static final int MORPHIC = 2;
    public static final int AWAKENED = 3;
    public static final int DIAMOND = 4;
    public static final int SILVER = 5;
    public static final int SYNTH = 6;
    public static final int AMPHIBIOUS = 7;
    public static final int TUMOR = 8;
    public static final int SPIDER = 9;
    public static final int CHAMELEON = 10;

    /** Key actions of {@code SelfKeyPayload}: the infusion each one needs is {@link #required}. */
    public static final int KEY_FINGERS = 0;
    public static final int KEY_CLIMB = 1;
    public static final int KEY_CHAMELEON = 2;

    private static final List<Holder<MobEffect>> TOXINS = List.of(MobEffects.POISON, MobEffects.WITHER, TTMobEffects.INFECTIOUS_VIS_EXHAUST,
            TTMobEffects.VIS_EXHAUST, TTMobEffects.THAUMARHIA, TTMobEffects.FLUX_TAINT);
    private static final List<Holder<MobEffect>> OWN_EFFECTS = List.of(MobEffects.JUMP, MobEffects.MOVEMENT_SPEED, MobEffects.REGENERATION,
            MobEffects.DAMAGE_RESISTANCE, MobEffects.INVISIBILITY);

    private SelfInfusions() {
    }

    /** Whether the effect is one of the Heart's taint effects (the toxins that are not vanilla poison or wither). */
    public static boolean isTaintEffect(Holder<MobEffect> effect) {
        return TOXINS.contains(effect) && !effect.equals(MobEffects.POISON) && !effect.equals(MobEffects.WITHER);
    }

    // ------------------------------------------------------------------ access

    public static SelfData data(Player player) {
        return player.getData(THInfusion.SELF);
    }

    public static boolean has(Player player, int id) {
        return data(player).has(id);
    }

    /** Stores the data and, on the server, tells the clients that can see the player. */
    public static void set(Player player, SelfData data) {
        player.setData(THInfusion.SELF, data);
        if (player instanceof ServerPlayer sp) {
            sync(sp);
        }
    }

    public static void sync(ServerPlayer player) {
        if (player instanceof FakePlayer || player.connection == null) {
            return;
        }
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SelfSyncPayload(player.getId(), data(player)));
    }

    /** The infusion a key action needs. */
    public static int required(int action) {
        return switch (action) {
            case KEY_FINGERS -> MORPHIC;
            case KEY_CLIMB -> SPIDER;
            case KEY_CHAMELEON -> CHAMELEON;
            default -> -1;
        };
    }

    // ------------------------------------------------------------------ keys (server side of M, C, X)

    /**
     * A key payload arrived. The player must hold the infusion (original check tested the creature array, so it refused every packet:
     * fixed). Returns whether it was accepted.
     */
    public static boolean handleKey(ServerPlayer player, int action) {
        int need = required(action);
        if (need < 0 || !has(player, need)) {
            // refused; the WARN is rate limited per player so a modified client cannot flood the log (launch audit horizons-A4)
            if (shouldWarnRefusal(player.getUUID(), System.nanoTime())) {
                ThaumicHorizons.LOG.warn("{} sent a self-infusion key ({}) without the infusion (further ones from this player "
                        + "are logged at debug for a minute)", player.getGameProfile().getName(), action);
            } else {
                ThaumicHorizons.LOG.debug("{} sent a self-infusion key ({}) without the infusion", player.getGameProfile().getName(), action);
            }
            return false;
        }
        SelfData d = data(player);
        switch (action) {
            case KEY_FINGERS -> player.openMenu(new SimpleMenuProvider((id, inv, pl) -> new FingersMenu(id, inv),
                    Component.translatable("container.thaumichorizons.fingers")));
            case KEY_CLIMB -> {
                set(player, d.withToggles(!d.climbOff(), d.invisibleOff()));
                toggleMessage(player, "message.thaumichorizons.self.climb_" + (d.climbOff() ? "on" : "off"));
            }
            case KEY_CHAMELEON -> {
                set(player, d.withToggles(d.climbOff(), !d.invisibleOff()));
                applyEffects(player);
                toggleMessage(player, "message.thaumichorizons.self.chameleon_" + (d.invisibleOff() ? "on" : "off"));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void toggleMessage(ServerPlayer player, String key) {
        player.sendSystemMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    // ------------------------------------------------------------------ effects

    /** Original {@code applyPlayerPotionInfusions}: endless, ambient, particle-less, not curable by milk. Cheap enough to repeat. */
    public static void applyEffects(ServerPlayer player) {
        SelfData d = data(player);
        if (d.has(QUICKSILVER)) {
            ensure(player, MobEffects.JUMP);
            ensure(player, MobEffects.MOVEMENT_SPEED);
        }
        if (d.has(AWAKENED)) {
            ensure(player, MobEffects.REGENERATION);
        }
        if (d.has(DIAMOND)) {
            ensure(player, MobEffects.DAMAGE_RESISTANCE);
        }
        if (d.has(CHAMELEON)) {
            if (d.invisibleOff()) {
                dropOwn(player, MobEffects.INVISIBILITY);
            } else {
                ensure(player, MobEffects.INVISIBILITY);
            }
        }
    }

    private static boolean isOwn(MobEffectInstance e) {
        return e.isInfiniteDuration() && e.isAmbient() && !e.isVisible();
    }

    private static void ensure(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance cur = player.getEffect(effect);
        if (cur != null && isOwn(cur) && cur.getAmplifier() == 0) {
            return;
        }
        if (cur != null && !isOwn(cur)) {
            if (cur.getAmplifier() > 0) {
                return;   // a stronger potion of the player's own wins until it runs out
            }
            player.removeEffect(effect);
        }
        MobEffectInstance next = new MobEffectInstance(effect, MobEffectInstance.INFINITE_DURATION, 0, true, false, true);
        next.getCures().clear();
        player.addEffect(next);
    }

    private static void dropOwn(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance cur = player.getEffect(effect);
        if (cur != null && isOwn(cur)) {
            player.removeEffect(effect);
        }
    }

    private static void clearEffects(ServerPlayer player) {
        for (Holder<MobEffect> h : OWN_EFFECTS) {
            dropOwn(player, h);
        }
    }

    /**
     * Silverwood Heart (original {@code livingTick}): poison, wither and the taint effects drop to level 0 and run out one tick
     * faster than they would.
     */
    private static void filterToxins(ServerPlayer player) {
        for (Holder<MobEffect> h : TOXINS) {
            MobEffectInstance cur = player.getEffect(h);
            if (cur == null) {
                continue;
            }
            boolean infinite = cur.isInfiniteDuration();
            if (!infinite && cur.getAmplifier() == 0 && cur.getDuration() <= 1) {
                continue;   // runs out by itself this tick
            }
            int duration = infinite ? cur.getDuration() : cur.getDuration() - 1;
            player.removeEffect(h);
            if (infinite || duration > 0) {
                player.addEffect(new MobEffectInstance(h, duration, 0, cur.isAmbient(), cur.isVisible(), cur.showIcon()));
            }
        }
    }

    // ------------------------------------------------------------------ warped tumor

    /**
     * Original {@code warpTumor}: while the tumor has room, warp moves out of the player into it, permanent first, then sticky
     * (Thaumaturge's normal warp), then temporary.
     */
    public static void warpTumor(ServerPlayer player) {
        SelfData d = data(player);
        int room = SelfConfig.tumorCapacity() - d.tumorWarpPermanent() - d.tumorWarp() - d.tumorWarpTemp();
        if (room <= 0) {
            return;
        }
        IPlayerWarp warp = WarpHelper.getWarp(player);
        int perm = Math.min(warp.get(WarpType.PERMANENT), room);
        room -= perm;
        int sticky = Math.min(warp.get(WarpType.NORMAL), room);
        room -= sticky;
        int temp = Math.min(warp.get(WarpType.TEMPORARY), room);
        if (perm + sticky + temp == 0) {
            return;
        }
        if (perm > 0) {
            WarpHelper.addWarp(player, -perm, WarpType.PERMANENT);
        }
        if (sticky > 0) {
            WarpHelper.addWarp(player, -sticky, WarpType.NORMAL);
        }
        if (temp > 0) {
            WarpHelper.addWarp(player, -temp, WarpType.TEMPORARY);
        }
        set(player, d.withTumor(d.tumorWarp() + sticky, d.tumorWarpTemp() + temp, d.tumorWarpPermanent() + perm));
    }

    /** What the tumor holds goes back to the player's warp (death, or the rebirth that replaces the body). */
    public static void returnWarp(ServerPlayer player) {
        SelfData d = data(player);
        if (d.tumorWarpPermanent() > 0) {
            WarpHelper.addWarp(player, d.tumorWarpPermanent(), WarpType.PERMANENT);
        }
        if (d.tumorWarp() > 0) {
            WarpHelper.addWarp(player, d.tumorWarp(), WarpType.NORMAL);
        }
        if (d.tumorWarpTemp() > 0) {
            WarpHelper.addWarp(player, d.tumorWarpTemp(), WarpType.TEMPORARY);
        }
    }

    // ------------------------------------------------------------------ life cycle

    /**
     * The Soul Beacon rebirth (the vat's hook): the old body's tumor warp comes back and its infusions go, then the vat's infusions
     * (the ids, zeros for free slots) take hold.
     */
    public static void rebirth(ServerPlayer player, int[] ids) {
        returnWarp(player);
        clearEffects(player);
        set(player, data(player).reset().withIds(ids));
        applyEffects(player);
        if (has(player, TUMOR)) {
            warpTumor(player);
        }
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new dev.movingcastle.thaumichorizons.api.SoulRebirthEvent(player, data(player).any()));
    }

    /** An ordinary death: the tumor's warp returns, the infusions are lost (the attachment is not copied to the new body). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && data(player).any()) {
            returnWarp(player);
            player.setData(THInfusion.SELF, data(player).reset());
        }
    }

    /** Last refusal WARN per player (nanoTime); written only on refused key packets, cleared on logout and server stop. */
    private static final Map<UUID, Long> LAST_REFUSAL_WARN = new HashMap<>();
    private static final long REFUSAL_WARN_INTERVAL = 60_000_000_000L;

    /** Whether a refused key packet from this player, at {@code now} (nanoTime), gets a WARN: at most one a minute per player. */
    public static boolean shouldWarnRefusal(UUID id, long now) {
        Long last = LAST_REFUSAL_WARN.get(id);
        if (last != null && now - last < REFUSAL_WARN_INTERVAL) {
            return false;
        }
        LAST_REFUSAL_WARN.put(id, now);
        return true;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_REFUSAL_WARN.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        LAST_REFUSAL_WARN.clear();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
            applyEffects(player);
            if (has(player, TUMOR)) {
                warpTumor(player);
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && data(player).any()) {
            sync(player);
        }
    }

    /** Silverwood Heart: taint cannot hurt. */
    @SubscribeEvent
    public static void onHurt(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof Player player && event.getSource().is(TTDamageTypes.TAINT) && has(player, SILVER)) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ the per-tick effects

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            if (player.isLocalPlayer() && has(player, SPIDER)) {
                climb(player);
            }
            return;
        }
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        SelfData d = data(sp);
        if (!d.any()) {
            return;
        }
        if (sp.tickCount % 30 == 0) {
            applyEffects(sp);
            if (d.has(TUMOR)) {
                warpTumor(sp);
            }
        }
        if (d.has(SILVER)) {
            filterToxins(sp);
        }
        if (d.has(SYNTH) && sp.tickCount % 200 == 0 && sp.getFoodData().needsFood() && sp.level().isDay()
                && sp.level().canSeeSky(sp.blockPosition())) {
            sp.getFoodData().eat(1, 0.0F);
        }
        if (d.has(AMPHIBIOUS) && sp.isInWater()) {
            sp.setAirSupply(sp.getMaxAirSupply());
        }
        if (d.has(SPIDER)) {
            climb(sp);
        }
    }

    /**
     * Spider Climb (original {@code livingTick}, both sides): pushing into a wall climbs it, letting go slides down slowly, sneaking
     * holds still, an overhang stops the climb. A fall never hurts while it holds. (Deviation: the slow slide only applies in the air,
     * so a jump beside a wall is not killed.)
     */
    public static void climb(Player player) {
        if (data(player).climbOff() || player.getAbilities().flying || player.isInWater() || player.isInLava()) {
            return;
        }
        Vec3 m = player.getDeltaMovement();
        if (player.horizontalCollision) {
            player.setDeltaMovement(m.x, player.isShiftKeyDown() ? 0.0 : 0.2, m.z);
            player.fallDistance = 0.0F;
            return;
        }
        if (player.onGround()) {
            return;
        }
        double half = player.getBbWidth() / 1.5;
        AABB box = new AABB(player.getX() - half, player.getY(), player.getZ() - half, player.getX() + half,
                player.getY() + player.getBbHeight() * 0.9, player.getZ() + half);
        if (player.level().getBlockCollisions(player, box).iterator().hasNext()) {
            player.setDeltaMovement(m.x, player.isShiftKeyDown() ? 0.0 : -0.15, m.z);
            player.fallDistance = 0.0F;
        }
    }
}
