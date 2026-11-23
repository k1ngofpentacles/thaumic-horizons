package dev.movingcastle.thaumichorizons.client;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THEntities;
import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THMenus;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Client wiring of the soul content (H2). */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SoulClient {
    private SoulClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(THBlocks.SOUL_SIEVE_BLOCK_ENTITY.get(), SoulMachineRenderers.Sieve::new);
        event.registerBlockEntityRenderer(THBlocks.INSPIRATRON_BLOCK_ENTITY.get(), SoulMachineRenderers.Inspiratron::new);
        event.registerBlockEntityRenderer(THBlocks.SOULFORGE_BLOCK_ENTITY.get(), SoulMachineRenderers.Soulforge::new);
        event.registerBlockEntityRenderer(THBlocks.SOUL_BEACON_BLOCK_ENTITY.get(), SoulMachineRenderers.Beacon::new);
        event.registerEntityRenderer(THEntities.LOST_SOUL.get(), LostSoulRenderer::new);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(THMenus.SOUL_SIEVE.get(), SoulScreens.Sieve::new);
        event.register(THMenus.INSPIRATRON.get(), SoulScreens.Inspiratron::new);
    }

    @SubscribeEvent
    public static void itemRenderers(RegisterClientExtensionsEvent event) {
        IClientItemExtensions ext = new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return SoulItemRenderer.INSTANCE;
            }
        };
        event.registerItem(ext, THItems.SOUL_SIEVE.get(), THItems.INSPIRATRON.get(), THItems.SOULFORGE.get(), THItems.SOUL_BEACON.get(),
                THItems.CORPSE_EFFIGY.get());
    }
}
