package dev.movingcastle.thaumichorizons.client.vat;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THVat;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client registration of the vat: the screen, the occupant renderer and the water tint of the glass shell. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VatClient {
    private VatClient() {
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(THVat.MENU.get(), VatScreen::new);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(THVat.CONTROLLER.get(), VatRenderer::new);
        event.registerBlockEntityRenderer(dev.movingcastle.thaumichorizons.registry.THInfusion.MATRIX_ENTITY.get(), MatrixRenderer::new);
    }
}
