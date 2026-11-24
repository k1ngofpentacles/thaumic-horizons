package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THPlanarBlocks;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

/**
 * The lost research Primordial Fossils (original {@code leviathan}, cell 20,10): picking up a Primordial Fossil raises the flag the entry waits on
 * (the host's scan key of the fossil item, the same one a scan sets, a hidden parent), then learns and completes the entry once its other parent, Pocket Plane,
 * is complete.
 */
public final class FossilPickup {
    public static final ResourceLocation FLAG = ResourceLocation.fromNamespaceAndPath("thaumaturge", "scanned/item/thaumichorizons/primordial_fossil");
    public static final ResourceLocation ENTRY = ThaumicHorizons.id("leviathan");

    private FossilPickup() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(FossilPickup::onPickup);
    }

    private static void onPickup(ItemEntityPickupEvent.Post event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !event.getOriginalStack().is(THPlanarBlocks.PRIMORDIAL_FOSSIL.asItem())) {
            return;
        }
        grant(player);
    }

    /** Sets the flag and, when Pocket Plane is complete, completes the entry; safe to repeat. */
    public static void grant(ServerPlayer player) {
        var knowledge = PlayerResearchAccess.of(player);
        if (knowledge.hasCompleted(ENTRY)) {
            return;
        }
        ResearchManager.complete(player, FLAG);
        if (ResearchManager.unlock(player, ENTRY) || knowledge.knows(ENTRY)) {
            ResearchManager.complete(player, ENTRY);
        }
    }
}
