package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** The Vis Dynamo's hold: a player using an unfocused wand while aiming at a dynamo pays it every 5 ticks (no mixin; an event). */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class MachineEvents {
    private MachineEvents() {
    }

    @SubscribeEvent
    public static void useTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)
                || !(event.getItem().getItem() instanceof ItemWand wand) || event.getDuration() % VisDynamoBlockEntity.INTERVAL != 0
                || !wand.socketedFocus(event.getItem()).isEmpty()) {
            return;
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK
                && level.getBlockEntity(block.getBlockPos()) instanceof VisDynamoBlockEntity dynamo) {
            dynamo.hold(level, player, event.getItem());
        }
    }
}
