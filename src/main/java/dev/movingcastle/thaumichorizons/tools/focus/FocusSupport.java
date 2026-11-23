package dev.movingcastle.thaumichorizons.tools.focus;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * What the three tool foci share: paying the per-block vis from the caster's hotbar wands (the way the Animation focus does, on top of
 * the spell's own small channel cost), the break permission check, and the per-player progress records of the channelled foci.
 * Progress is kept on the server as {@code (block, progress, last pulse)}; the beam pulses every 4 to 12 ticks, so the ticks since the
 * previous pulse are counted instead of one per tick, and a beam that leaves the block for more than a pulse simply restarts the count
 * (nothing ticks per player: idle foci cost nothing).
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class FocusSupport {
    /** The longest gap that still counts as one continuous beam (the spell pulses every 4 to 12 ticks). */
    public static final int CONTINUOUS_TICKS = 12;

    private static final Map<UUID, Track> LIQUEFACTION = new HashMap<>();
    private static final Map<UUID, Track> DISINTEGRATION = new HashMap<>();

    private FocusSupport() {
    }

    /** Progress of one player's beam on one block. */
    public static final class Track {
        @Nullable
        public BlockPos pos;
        public double progress;
        public long last = Long.MIN_VALUE / 2;
        public long lastSound = Long.MIN_VALUE / 2;
        @Nullable
        public Object plan;
        @Nullable
        public net.minecraft.world.level.block.state.BlockState state;
    }

    static Map<UUID, Track> liquefaction() {
        return LIQUEFACTION;
    }

    static Map<UUID, Track> disintegration() {
        return DISINTEGRATION;
    }

    /** The record of a player, created on the first pulse. */
    static Track track(Map<UUID, Track> map, ServerPlayer player) {
        return map.computeIfAbsent(player.getUUID(), id -> new Track());
    }

    /** Ticks this pulse stands for: the gap since the previous one while the beam is continuous, otherwise one. */
    static int ticksSince(Track track, long now) {
        long gap = now - track.last;
        return gap >= 1 && gap <= CONTINUOUS_TICKS ? (int) gap : 1;
    }

    public static void forget(ServerPlayer player) {
        LIQUEFACTION.remove(player.getUUID());
        DISINTEGRATION.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LIQUEFACTION.remove(event.getEntity().getUUID());
        DISINTEGRATION.remove(event.getEntity().getUUID());
    }

    // ---------------------------------------------------------------- vis
    /** Cost map of centivis (1 vis = 100) per primal. */
    public static Map<ResourceKey<IAspect>, Integer> cost(int ignis, int perditio, int terra, int aer) {
        Map<ResourceKey<IAspect>, Integer> cost = new LinkedHashMap<>();
        if (aer > 0) {
            cost.put(TTAspects.AER, aer);
        }
        if (ignis > 0) {
            cost.put(TTAspects.IGNIS, ignis);
        }
        if (terra > 0) {
            cost.put(TTAspects.TERRA, terra);
        }
        if (perditio > 0) {
            cost.put(TTAspects.PERDITIO, perditio);
        }
        return cost;
    }

    /** Whether a wand in the caster's hotbar holds the vis (creative casters always do). Nothing is spent. */
    public static boolean canPay(ServerPlayer player, Map<ResourceKey<IAspect>, Integer> cost) {
        return player.getAbilities().instabuild || WandVisHelper.consumeSpecificFromHotbar(player, cost, false);
    }

    /** Spends the vis from the first hotbar wand that holds it; false (nothing spent) when none does. Creative casters pay nothing. */
    public static boolean pay(ServerPlayer player, Map<ResourceKey<IAspect>, Integer> cost) {
        return player.getAbilities().instabuild || WandVisHelper.consumeSpecificFromHotbar(player, cost, true);
    }

    public static void noVis(ServerPlayer player) {
        player.connection.send(new ClientboundSetActionBarTextPacket(
                Component.translatable("thaumichorizons.tools.novis").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
    }

    // ---------------------------------------------------------------- protection
    /** The original posted a break event as the player; so do we (claims and protection mods can refuse), and spawn protection applies. */
    public static boolean mayBreak(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        return !NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)).isCanceled();
    }
}
