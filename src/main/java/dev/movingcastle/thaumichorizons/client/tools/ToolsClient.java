package dev.movingcastle.thaumichorizons.client.tools;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THTools;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.TntRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client registration for the H5 tools (own class, so the shared client setup stays untouched): renderers, the injector screen, the phial tint. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ToolsClient {
    private ToolsClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        // original: the phial is a billboard of its icon tinted by the potion colour; the syringe flies as its icon too
        event.registerEntityRenderer(THTools.THROWN_BLAST_PHIAL.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(THTools.SYRINGE.get(), ThrownItemRenderer::new);
        // original: the block renderer with the alchemite block (vanilla TNT's pulse and flash)
        event.<PrimedTnt>registerEntityRenderer(THTools.PRIMED_ALCHEMITE.get(), TntRenderer::new);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(THTools.INJECTOR_MENU.get(), InjectorScreen::new);
    }

    private static final int BLOOD_TINT = 0xFFEC4A50;

    /** The blast phial's liquid layer (tint 1) is grey art tinted by the potion colour (red when absent, like the injection). */
    @SubscribeEvent
    public static void itemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
            if (tintIndex != 1) return 0xFFFFFFFF;
            return contents != null && contents.customColor().isPresent() ? 0xFF000000 | contents.customColor().get() : 0xFFFF0000;
        }, THTools.BLAST_PHIAL.get());
        // the Blood Phial's overlay (host phial_overlay, grey) is tinted a blood red: its old own liquid layer averaged (175, 55, 59)
        event.register((stack, tintIndex) -> tintIndex == 1 ? BLOOD_TINT : 0xFFFFFFFF, THTools.BLAST_PHIAL_BLOOD.get());
    }
}
