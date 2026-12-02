package dev.movingcastle.thaumichorizons.tenancy;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.network.TenancySyncPayload;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The Second Tenancy's service (H9-1): reads and writes the soul record, joining, the creed. Nothing ticks. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class Tenancy {
    /** The hub research: the notes found from a former tenant. */
    public static final ResourceLocation HUB = ThaumicHorizons.id("second_tenancy");
    /** Hidden entry granted by code when all six creed lines are met. */
    public static final ResourceLocation CREED_ENTRY = ThaumicHorizons.id("tenancy_creed");
    /** The rank a player holds at joining (1 Lodger; USER card H1, 2026-12-02, docs/design/horizons-h9-1-decisions.md). */
    public static final int RANK_AT_JOINING = 1;
    /** Creed lines the vat speaks at joining. */
    public static final int JOINING_LINES = 4;

    private Tenancy() {
    }

    public static TenancyData get(Player player) {
        return player.getData(THInfusion.TENANCY);
    }

    /** Stores the record and, when it changed, syncs it to that player only. */
    public static void set(ServerPlayer player, TenancyData data) {
        TenancyData old = get(player);
        if (old.equals(data)) {
            return;
        }
        player.setData(THInfusion.TENANCY, data);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        if (player instanceof FakePlayer || player.connection == null) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new TenancySyncPayload(get(player)));
    }

    /** Joins the school at {@link #RANK_AT_JOINING}; false when already joined. */
    public static boolean join(ServerPlayer player) {
        TenancyData d = get(player);
        if (d.joined()) {
            return false;
        }
        set(player, d.withJoined(RANK_AT_JOINING));
        return true;
    }

    /** The rank a Signing for this player would seal: one above the held rank (a player not joined is offered the first Signing, rank 2). */
    public static int nextRank(Player player) {
        return Math.max(get(player).rank(), 1) + 1;
    }

    /** What the recipe still needs of the player, as the lang key tails {@code joined, research, hint, conditioning}, in that order. */
    public static List<String> missing(ServerPlayer player, SigningRecipe recipe) {
        TenancyData d = get(player);
        List<String> out = new ArrayList<>();
        if (!d.joined()) {
            out.add("joined");
        }
        if (!PlayerResearchAccess.of(player).hasCompleted(recipe.research())) {
            out.add("research");
        }
        if (!recipe.hints().isEmpty() && recipe.hints().stream().noneMatch(d.hints()::contains)) {
            out.add("hint");
        }
        if (!recipe.conditioning().test(d.conditioning())) {
            out.add("conditioning");
        }
        return out;
    }

    /** Tells the player, in one system message, each requirement the Signing lacks. */
    public static void announceMissing(ServerPlayer player, List<String> missing) {
        MutableComponent msg = Component.empty();
        for (int i = 0; i < missing.size(); i++) {
            if (i > 0) {
                msg.append("\n");
            }
            msg.append(Component.translatable("message.thaumichorizons.signing.missing." + missing.get(i)));
        }
        player.sendSystemMessage(msg.withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    /** A Signing completed: the rank is sealed and the player is told. */
    public static void seal(ServerPlayer player, int rank) {
        set(player, get(player).withRank(rank));
        player.sendSystemMessage(Component.translatable("message.thaumichorizons.signing.sealed." + rank)
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
    }

    /**
     * TEST ONLY: sets the hint entries and the four branch conditionings on a player's record, so a GameTest can meet a Signing's
     * requirements before H9-2 (which fills them in play) exists. Not for play code.
     */
    public static void setHintsAndConditioning(ServerPlayer player, Set<ResourceLocation> hints, List<Float> conditioning) {
        set(player, get(player).withHintsAndConditioning(hints, conditioning));
    }

    /** Marks creed line 1..6 as met; the sixth bit completes the creed entry. */
    public static void meetCreedLine(ServerPlayer player, int line) {
        if (line < 1 || line > TenancyData.CREED_LINES) {
            return;
        }
        TenancyData d = get(player);
        int bits = d.creedLines() | (1 << (line - 1));
        if (bits != d.creedLines()) {
            set(player, d.withCreedLines(bits));
        }
        if (bits == TenancyData.ALL_CREED_LINES) {
            ResearchManager.complete(player, CREED_ENTRY);
        }
    }

    /**
     * The rebirth hook (called after the vat's infusions took hold): a player not yet joined, reborn with at least one self-infusion
     * and holding the hub research, joins and hears creed lines 1-4.
     */
    public static void onRebirth(ServerPlayer player, boolean carriesInfusion) {
        if (!carriesInfusion || get(player).joined() || !PlayerResearchAccess.of(player).hasCompleted(HUB)) {
            return;
        }
        if (!join(player)) {
            return;
        }
        for (int line = 1; line <= JOINING_LINES; line++) {
            player.sendSystemMessage(Component.translatable("message.thaumichorizons.tenancy.creed." + line)
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            meetCreedLine(player, line);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !get(player).isEmpty()) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !get(player).isEmpty()) {
            sync(player);
        }
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !get(player).isEmpty()) {
            sync(player);
        }
    }
}
