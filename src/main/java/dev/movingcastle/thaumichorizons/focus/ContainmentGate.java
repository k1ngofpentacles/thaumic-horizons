package dev.movingcastle.thaumichorizons.focus;

import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.jar.Jars;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * "You need an empty warded jar to capture a creature!" A spell with the Containment part only casts while the caster carries an empty
 * jar and has room for the filled one. The check runs on {@link SpellCastEvent.Pre}, before any vis is paid; a refused channel stops.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class ContainmentGate {
    public static final ResourceKey<SpellPart> PART = ResourceKey.create(SpellPart.REGISTRY_KEY, ThaumicHorizons.id("containment"));

    private ContainmentGate() {
    }

    public static boolean contains(SpellNode node) {
        if (node.part().equals(PART)) {
            return true;
        }
        for (SpellNode child : node.children()) {
            if (contains(child)) {
                return true;
            }
        }
        return false;
    }

    public static void refuse(ServerPlayer player) {
        player.connection.send(new ClientboundSetActionBarTextPacket(
                Component.translatable("thaumichorizons.noJar").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
    }

    @SubscribeEvent
    public static void onCast(SpellCastEvent.Pre event) {
        if (event.caster() instanceof ServerPlayer player && contains(event.spell().root()) && !Jars.canJar(player)) {
            event.setCanceled(true);
            refuse(player);
        }
    }
}
