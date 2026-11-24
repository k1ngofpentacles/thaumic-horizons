package dev.movingcastle.thaumichorizons.planar.gate;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** A wand right-click on a receptacle that holds a keystone and has no open gateway opens one. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class GateEvents {
    private GateEvents() {
    }

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getItemStack().getItem() instanceof ItemWand)
                || !(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(level.getBlockEntity(event.getPos()) instanceof ReceptacleBlockEntity be) || be.key == null || be.open) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        Gateways.Result r = Gateways.open(level, event.getPos(), be, event.getItemStack(), player);
        String msg = switch (r) {
            case BANNED -> "gateway_banned";
            case FULL -> "gateway_full";
            case NO_FRAME -> "gateway_no_frame";
            case NO_VIS -> "gateway_no_vis";
            case NO_PLANE -> "plane_missing";
            default -> null;
        };
        if (msg != null) {
            player.displayClientMessage(Component.translatable("message.thaumichorizons." + msg), true);
        }
    }
}
