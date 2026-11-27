package dev.movingcastle.thaumichorizons.client.species;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THSpecies;
import dev.movingcastle.thaumichorizons.species.Sheeder;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.CowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.PigRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.SheepRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client side of H3-1: every species mob wears a vanilla model with its original texture (LGPL), as the original did. The
 * sheep are drawn by the vanilla sheep renderer (the original registered none either, so the colour cycling shows).
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SpeciesClient {
    private SpeciesClient() {
    }

    static ResourceLocation tex(String name) {
        return ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "textures/entity/" + name + ".png");
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(THSpecies.CHOCOLATE_COW.get(), ChocolateCowRenderer::new);
        event.registerEntityRenderer(THSpecies.CHROMATIC_SHEEP.get(), SheepRenderer::new);
        event.registerEntityRenderer(THSpecies.SELF_SHEARING_SHEEP.get(), SheepRenderer::new);
        event.registerEntityRenderer(THSpecies.SHEEDER.get(), SheederRenderer::new);
        event.registerEntityRenderer(THSpecies.SCHOLAR_CHICKEN.get(), ctx -> new TexturedChickenRenderer(ctx, "scholar_chicken"));
        event.registerEntityRenderer(THSpecies.GOLD_CHICKEN.get(), ctx -> new TexturedChickenRenderer(ctx, "gold_chicken"));
        event.registerEntityRenderer(THSpecies.ORE_BOAR.get(), OreBoarRenderer::new);
        event.registerEntityRenderer(THSpecies.TAINTFEEDER.get(), TaintfeederRenderer::new);
    }

    // ------------------------------------------------------------------ renderers

    static final class ChocolateCowRenderer extends CowRenderer {
        private static final ResourceLocation TEXTURE = tex("chocolate_cow");

        ChocolateCowRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Cow cow) {
            return TEXTURE;
        }
    }

    static final class TexturedChickenRenderer extends ChickenRenderer {
        private final ResourceLocation texture;

        TexturedChickenRenderer(EntityRendererProvider.Context context, String name) {
            super(context);
            texture = tex(name);
        }

        @Override
        public ResourceLocation getTextureLocation(Chicken chicken) {
            return texture;
        }
    }

    static final class OreBoarRenderer extends PigRenderer {
        private static final ResourceLocation TEXTURE = tex("ore_boar");

        OreBoarRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Pig pig) {
            return TEXTURE;
        }
    }

    /** The pig with pulsing glowing eyes and a soft glow cross over its back (our own art in place of Thaumcraft's node strip). */
    static final class TaintfeederRenderer extends PigRenderer {
        private static final ResourceLocation TEXTURE = tex("taintfeeder");

        TaintfeederRenderer(EntityRendererProvider.Context context) {
            super(context);
            addLayer(new EyesPulseLayer(this));
            addLayer(new GlowCrossLayer(this));
        }

        @Override
        public ResourceLocation getTextureLocation(Pig pig) {
            return TEXTURE;
        }
    }

    /** The silk fleece of the sheeder, drawn over the spider body while it has not been shorn. */
    static final class SheederRenderer extends MobRenderer<Sheeder, SpiderModel<Sheeder>> {
        private static final ResourceLocation TEXTURE = tex("sheeder");

        SheederRenderer(EntityRendererProvider.Context context) {
            super(context, new SpiderModel<>(context.bakeLayer(ModelLayers.SPIDER)), 1.0F);
            addLayer(new FleeceLayer(this));
        }

        @Override
        protected float getFlipDegrees(Sheeder sheeder) {
            return 180.0F;
        }

        @Override
        public ResourceLocation getTextureLocation(Sheeder sheeder) {
            return TEXTURE;
        }
    }

    // ------------------------------------------------------------------ layers

    static final class FleeceLayer extends RenderLayer<Sheeder, SpiderModel<Sheeder>> {
        private static final ResourceLocation OVERLAY = tex("sheeder_overlay");

        FleeceLayer(RenderLayerParent<Sheeder, SpiderModel<Sheeder>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Sheeder sheeder, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (sheeder.isSheared() || sheeder.isInvisible()) {
                return;
            }
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(OVERLAY));
            getParentModel().renderToBuffer(pose, vc, light, LivingEntityRenderer.getOverlayCoords(sheeder, 0.0F), -1);
        }
    }

    /**
     * Original {@code taintfeeder_eyes.png}: full-bright, blended by alpha (GL 770/771, not additive: the sheet covers the whole
     * pig), alpha 0.32 + 0.32 sin(8 degrees per tick of a 45-tick loop).
     */
    static final class EyesPulseLayer extends RenderLayer<Pig, PigModel<Pig>> {
        private static final ResourceLocation EYES = tex("taintfeeder_eyes");

        EyesPulseLayer(RenderLayerParent<Pig, PigModel<Pig>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Pig pig, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (pig.isInvisible()) {
                return;
            }
            float alpha = 0.32F + 0.32F * (float) Math.sin(Math.toRadians((ageInTicks % 45.0F) * 8.0F));
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(EYES));
            int a = (int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
            getParentModel().renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, (a << 24) | 0xFFFFFF);
        }
    }

    /** Two crossed vertical glow quads at the pig's middle, additive, colour 0xAAB1FF as the original strip, pulsing. */
    static final class GlowCrossLayer extends RenderLayer<Pig, PigModel<Pig>> {
        private static final ResourceLocation GLOW = tex("taintfeeder_glow");

        GlowCrossLayer(RenderLayerParent<Pig, PigModel<Pig>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Pig pig, float limbSwing, float limbSwingAmount,
                           float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (pig.isInvisible() || pig.isBaby()) {
                return;
            }
            float a = 0.75F + 0.2F * (float) Math.sin(Math.toRadians((ageInTicks % 60.0F) * 6.0F));
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(GLOW));
            PoseStack.Pose last = pose.last();
            float y = 0.99F;
            // wide enough that the halo clears the body (its middle is hidden inside the pig); the original strip's half-size is 2
            float h = 1.1F;
            quad(vc, last, -h, y - h, 0.0F, h, y + h, 0.0F, a);
            quad(vc, last, 0.0F, y - h, -h, 0.0F, y + h, h, a);
        }

        private static void quad(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float alpha) {
            int a = (int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
            vertex(vc, pose, x0, y1, z0, 0.0F, 0.0F, a);
            vertex(vc, pose, x0, y0, z0, 0.0F, 1.0F, a);
            vertex(vc, pose, x1, y0, z1, 1.0F, 1.0F, a);
            vertex(vc, pose, x1, y1, z1, 1.0F, 0.0F, a);
            // and the back, so the glow shows from both sides
            vertex(vc, pose, x1, y1, z1, 1.0F, 0.0F, a);
            vertex(vc, pose, x1, y0, z1, 1.0F, 1.0F, a);
            vertex(vc, pose, x0, y0, z0, 0.0F, 1.0F, a);
            vertex(vc, pose, x0, y1, z0, 0.0F, 0.0F, a);
        }

        private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, int alpha) {
            // the eyes render type adds colour and ignores alpha: the colour itself is dimmed (the texture is premultiplied)
            vc.addVertex(pose, x, y, z).setColor(0xAA * alpha / 255, 0xB1 * alpha / 255, 0xFF * alpha / 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(0xF000F0).setNormal(pose, 0.0F, 1.0F, 0.0F);
        }
    }
}
