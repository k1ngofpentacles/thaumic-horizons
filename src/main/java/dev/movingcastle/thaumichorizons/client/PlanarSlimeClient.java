package dev.movingcastle.thaumichorizons.client;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THPlanarBlocks;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.SlimeRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Slime;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The Meat and Mercurial Slime draw with the vanilla slime model (inner body, outer gel, face) and their own textures. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PlanarSlimeClient {
    private PlanarSlimeClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(THPlanarBlocks.MEAT_SLIME.get(), c -> new Textured(c, ThaumicHorizons.id("textures/entity/meat_slime.png")));
        event.registerEntityRenderer(THPlanarBlocks.MERCURIAL_SLIME.get(), c -> new Textured(c, ThaumicHorizons.id("textures/entity/mercurial_slime.png")));
        event.registerEntityRenderer(THPlanarBlocks.VOLT_SLIME.get(), c -> new Textured(c, ThaumicHorizons.id("textures/entity/volt_slime.png")));
        event.registerEntityRenderer(THPlanarBlocks.MED_SLIME.get(), c -> new Textured(c, ThaumicHorizons.id("textures/entity/med_slime.png")));
    }

    private static final class Textured extends SlimeRenderer {
        private final ResourceLocation texture;

        Textured(EntityRendererProvider.Context context, ResourceLocation texture) {
            super(context);
            this.texture = texture;
        }

        @Override
        public ResourceLocation getTextureLocation(Slime slime) {
            return this.texture;
        }
    }
}
