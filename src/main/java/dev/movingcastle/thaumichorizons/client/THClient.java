package dev.movingcastle.thaumichorizons.client;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THEntities;
import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THMenus;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client-only registration. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class THClient {
    private THClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(THEntities.INCUBATED_EGG.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void jarRenderer(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(dev.movingcastle.thaumichorizons.registry.THBlocks.SOUL_JAR_BLOCK_ENTITY.get(), SoulJarRenderer::new);
    }

    @SubscribeEvent
    public static void dimensionEffects(net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent event) {
        event.register(ThaumicHorizons.id("pocket_plane"), new PlaneEffects());
    }

    @SubscribeEvent
    public static void particles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(dev.movingcastle.thaumichorizons.registry.THParticles.CONTAINMENT.get(), ContainmentParticle.Provider::new);
    }

    @SubscribeEvent
    public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(THMenus.SEROCONVERTER.get(), SeroconverterScreen::new);
    }

    /** The injection's syringe is grey art tinted by the potion colour (original: the colour of the essentia mix; red when absent). */
    @SubscribeEvent
    public static void itemColours(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            net.minecraft.world.item.alchemy.PotionContents contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
            return tintIndex == 0 && contents != null && contents.customColor().isPresent() ? 0xFF000000 | contents.customColor().get() : 0xFFFF0000;
        }, THItems.INJECTION.get());
        // wisp essence: grey art tinted by the aspect colour
        event.register((stack, tintIndex) -> 0xFF000000 | dev.movingcastle.thaumichorizons.item.WispEssenceItem.colorOf(stack),
                dev.movingcastle.thaumichorizons.registry.THPlanar.WISP_ESSENCE.get());
    }
}
