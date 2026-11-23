package dev.movingcastle.thaumichorizons.client.self;

import com.leclowndu93150.thaumaturge.client.screen.AbstractTTContainerScreen;
import com.leclowndu93150.thaumaturge.client.screen.TTScreenTextures;
import com.mojang.blaze3d.platform.InputConstants;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.network.SelfKeyPayload;
import dev.movingcastle.thaumichorizons.registry.THMenus;
import dev.movingcastle.thaumichorizons.self.FingersMenu;
import dev.movingcastle.thaumichorizons.self.SelfInfusions;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client side of the self-infusions (H4): the keys M (Morphic Fingers), C (Spider Climb), X (Chameleon Skin), bound by default (the
 * original shipped them unbound while every text said M, C and X), and the Morphic Fingers screen. A key sends a payload only when
 * the player holds the infusion; the server checks again.
 */
public final class SelfClient {
    public static final String CATEGORY = "key.categories.thaumichorizons";
    public static final KeyMapping FINGERS = new KeyMapping("key.thaumichorizons.fingers", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, CATEGORY);
    public static final KeyMapping CLIMB = new KeyMapping("key.thaumichorizons.climb", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping CHAMELEON = new KeyMapping("key.thaumichorizons.chameleon", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);

    private SelfClient() {
    }

    @EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(FINGERS);
            event.register(CLIMB);
            event.register(CHAMELEON);
        }

        @SubscribeEvent
        public static void screens(RegisterMenuScreensEvent event) {
            event.register(THMenus.FINGERS.get(), FingersScreen::new);
        }
    }

    @EventBusSubscriber(modid = ThaumicHorizons.MODID, value = Dist.CLIENT)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            press(mc, FINGERS, SelfInfusions.KEY_FINGERS);
            press(mc, CLIMB, SelfInfusions.KEY_CLIMB);
            press(mc, CHAMELEON, SelfInfusions.KEY_CHAMELEON);
        }

        private static void press(Minecraft mc, KeyMapping key, int action) {
            while (key.consumeClick()) {
                if (mc.screen == null && SelfInfusions.has(mc.player, SelfInfusions.required(action))) {
                    PacketDistributor.sendToServer(new SelfKeyPayload(action));
                }
            }
        }
    }

    /** The workbench texture of Thaumaturge's arcane workbench: the same layout, no cost read-out. */
    public static final class FingersScreen extends AbstractTTContainerScreen<FingersMenu> {
        public FingersScreen(FingersMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title, TTScreenTextures.ARCANE_WORKBENCH, 190, 234);
        }

        @Override
        protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        }
    }
}
