package dev.movingcastle.thaumichorizons.planar.cloud;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THPlanarBlocks;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Wand pick-up of a planar cloud (original {@code BlockCloud.onBlockActivated}) and the lost research Planar Clouds (original {@code planarClouds}, cell
 * 20,6), which a cloud item in the inventory unlocks (the {@link dev.movingcastle.thaumichorizons.planar.FossilPickup} pattern).
 * Right-clicking a cloud with a wand, once the research is complete, costs 100 Aer vis and turns the block into an invulnerable item of itself.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class CloudPickup {
    public static final ResourceLocation ENTRY = ThaumicHorizons.id("planar_clouds");
    /** The host's scan key of the (Mundane) Cloud item: raised by picking up any cloud, the hidden parent of the entry. */
    public static final ResourceLocation FLAG = ResourceLocation.fromNamespaceAndPath("thaumaturge", "scanned/item/thaumichorizons/cloud");

    private CloudPickup() {
    }

    /** The original's {@code consumeVis(AIR, 100)}: 100 vis is 10 000 centivis here. */
    public static Map<ResourceKey<IAspect>, Integer> cost() {
        return Map.of(TTAspects.AER, 10000);
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ItemWand) || !(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof CloudBlock) || !PlayerResearchAccess.of(player).hasCompleted(ENTRY)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        pickUp(level, player, stack, pos, state);
    }

    /** Pays the vis and replaces the cloud by its item; false (and a message) when the wand cannot pay. */
    public static boolean pickUp(ServerLevel level, ServerPlayer player, ItemStack wand, BlockPos pos, BlockState state) {
        if (!WandVisHelper.payCosts(wand, player, cost(), true, false)) {
            player.displayClientMessage(Component.translatable("message.thaumichorizons.cloud_no_vis"), true);
            return false;
        }
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(state.getBlock()));
        item.setInvulnerable(true);
        item.setDefaultPickUpDelay();
        level.removeBlock(pos, false);
        level.addFreshEntity(item);
        return true;
    }

    @SubscribeEvent
    public static void onPickup(ItemEntityPickupEvent.Post event) {
        if (event.getPlayer() instanceof ServerPlayer player && isCloud(event.getOriginalStack())) {
            grant(player);
        }
    }

    public static boolean isCloud(ItemStack stack) {
        return THPlanarBlocks.CLOUDS.values().stream().anyMatch(b -> stack.is(b.asItem()));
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
