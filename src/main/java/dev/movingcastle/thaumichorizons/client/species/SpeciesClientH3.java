package dev.movingcastle.thaumichorizons.client.species;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THSpecies;
import dev.movingcastle.thaumichorizons.species.LunarWolf;
import net.minecraft.client.model.CatModel;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.OcelotModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.entity.layers.CatCollarLayer;
import net.minecraft.client.renderer.entity.layers.HorseArmorLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Horse;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client side of H3-2 (cat, dog and horse lines). Vanilla models with the original textures for the cats and wolves; the
 * Familiar's witch hat is built on a copy of the cat model; the Lunar Wolf gets a moon glow of our own art at night; the horses
 * wear the vanilla black horse (the original's 128 x 128 skins are laid out for the 1.7.10 horse model and do not map onto the
 * 1.21 one) with a glow mask of our own on the parts the original colours (Nightmare: mane, tail, hooves, eyes; Endersteed: eyes).
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SpeciesClientH3 {
    public static final ModelLayerLocation FAMILIAR_MODEL = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "familiar"), "main");
    private static final ResourceLocation BLACK_HORSE = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_black.png");

    private SpeciesClientH3() {
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(FAMILIAR_MODEL, SpeciesClientH3::familiarLayer);
    }

    /** The cat's body with a witch's hat on its head (the original's five boxes: brim, three cone tiers, buckle). */
    private static LayerDefinition familiarLayer() {
        MeshDefinition mesh = OcelotModel.createBodyMesh(CubeDeformation.NONE);
        PartDefinition head = mesh.getRoot().getChild("head");
        head.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(16, 24).addBox(-3.0F, -3.0F, -3.5F, 6.0F, 1.0F, 6.0F)
                .texOffs(48, 0).addBox(-1.5F, -5.0F, -2.0F, 3.0F, 2.0F, 3.0F)
                .texOffs(48, 8).addBox(-1.0F, -6.0F, -1.5F, 2.0F, 1.0F, 2.0F)
                .texOffs(48, 11).addBox(-0.5F, -7.0F, -1.0F, 1.0F, 1.0F, 1.0F)
                .texOffs(48, 13).addBox(-1.0F, -4.0F, -3.0F, 2.0F, 1.0F, 1.0F), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(THSpecies.GUARDIAN_PANTHER.get(), PantherRenderer::new);
        event.registerEntityRenderer(THSpecies.GRAVEKEEPER.get(), ctx -> new TexturedCatRenderer(ctx, "gravekeeper", null));
        event.registerEntityRenderer(THSpecies.FAMILIAR.get(), ctx -> new TexturedCatRenderer(ctx, "familiar", FAMILIAR_MODEL));
        event.registerEntityRenderer(THSpecies.SEAWOLF.get(), ctx -> new TexturedWolfRenderer(ctx, "seawolf"));
        event.registerEntityRenderer(THSpecies.NETHER_HOUND.get(), ctx -> new TexturedWolfRenderer(ctx, "netherhound"));
        event.registerEntityRenderer(THSpecies.LUNAR_WOLF.get(), LunarWolfRenderer::new);
        event.registerEntityRenderer(THSpecies.ENDERSTEED.get(), (EntityRendererProvider) (ctx -> new GlowHorseRenderer((EntityRendererProvider.Context) ctx, "endersteed_glow", 0.0F)));
        event.registerEntityRenderer(THSpecies.NIGHTMARE.get(), (EntityRendererProvider) (ctx -> new GlowHorseRenderer((EntityRendererProvider.Context) ctx, "nightmare_glow", 0.3F)));
        event.registerEntityRenderer(THSpecies.EMBER.get(), NoopRenderer::new);
    }

    // ------------------------------------------------------------------ cats

    /**
     * The panther: the cat model drawn twice as large again, without a collar, in the vanilla ocelot skin (the original's
     * {@code RenderOcelot} default; referenced, not copied).
     */
    static final class PantherRenderer extends CatRenderer {
        private static final ResourceLocation OCELOT = ResourceLocation.withDefaultNamespace("textures/entity/cat/ocelot.png");

        @Override
        public ResourceLocation getTextureLocation(Cat cat) {
            return cat instanceof dev.movingcastle.thaumichorizons.species.GuardianPanther p && p.hasOcelotSkin() ? OCELOT : super.getTextureLocation(cat);
        }

        PantherRenderer(EntityRendererProvider.Context context) {
            super(context);
            layers.removeIf(layer -> layer instanceof CatCollarLayer);
            shadowRadius = 1.0F;
        }

        @Override
        protected void scale(Cat cat, PoseStack pose, float partial) {
            super.scale(cat, pose, partial);
            pose.scale(2.0F, 2.0F, 2.0F);
        }
    }

    /** A cat with its own texture, and optionally its own model layer (the Familiar's hat). */
    static final class TexturedCatRenderer extends CatRenderer {
        private final ResourceLocation texture;

        TexturedCatRenderer(EntityRendererProvider.Context context, String name, ModelLayerLocation modelLayer) {
            super(context);
            texture = SpeciesClient.tex(name);
            layers.removeIf(layer -> layer instanceof CatCollarLayer);
            if (modelLayer != null) {
                model = new CatModel<>(context.bakeLayer(modelLayer));
            }
        }

        @Override
        public ResourceLocation getTextureLocation(Cat cat) {
            return texture;
        }
    }

    // ------------------------------------------------------------------ wolves

    static class TexturedWolfRenderer extends WolfRenderer {
        private final ResourceLocation texture;

        TexturedWolfRenderer(EntityRendererProvider.Context context, String name) {
            super(context);
            texture = SpeciesClient.tex(name);
        }

        @Override
        public ResourceLocation getTextureLocation(Wolf wolf) {
            return texture;
        }
    }

    /** A glowing moon over the lunar wolf's head at night: size and light follow the moon (our own art, in place of the node sprite). */
    static final class LunarWolfRenderer extends TexturedWolfRenderer {
        private static final ResourceLocation GLOW = SpeciesClient.tex("lunar_glow");

        LunarWolfRenderer(EntityRendererProvider.Context context) {
            super(context, "lunarwolf");
        }

        @Override
        public void render(Wolf wolf, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(wolf, yaw, partial, pose, buffers, light);
            // The clock, as the original renderer (time of day >= 12000): Level.isDay() is always true on the client, where
            // the sky darkening is never updated, so LunarWolf.isNight cannot be asked here.
            if (!(wolf instanceof LunarWolf) || wolf.isInvisible() || wolf.level().dimensionType().hasFixedTime()
                    || wolf.level().getDayTime() % 24000L < 12000L) {
                return;
            }
            float moon = wolf.level().getMoonBrightness();
            float half = 0.3F + 0.5F * moon;
            float alpha = 0.35F + 0.25F * moon + 0.1F * (float) Math.sin((wolf.tickCount + partial) * 0.2F);
            pose.pushPose();
            pose.translate(0.0F, wolf.getBbHeight() / 1.75F, 0.0F);
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(GLOW));
            PoseStack.Pose last = pose.last();
            int a = (int) (Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F);
            glow(vc, last, -half, -half, 0.0F, 1.0F, a);
            glow(vc, last, half, -half, 1.0F, 1.0F, a);
            glow(vc, last, half, half, 1.0F, 0.0F, a);
            glow(vc, last, -half, half, 0.0F, 0.0F, a);
            pose.popPose();
        }

        private static void glow(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float u, float v, int alpha) {
            // the eyes render type adds colour and ignores alpha: the colour itself is dimmed (the texture is premultiplied)
            vc.addVertex(pose, x, y, 0.0F).setColor(0xAA * alpha / 255, 0xB1 * alpha / 255, 0xFF * alpha / 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(0xF000F0).setNormal(pose, 0.0F, 0.0F, 1.0F);
        }
    }

    // ------------------------------------------------------------------ horses

    /**
     * The vanilla horse model in the vanilla black skin (by reference) with the vanilla armour layer and a full-bright glow mask
     * of our own, laid out on the 1.21 horse UV: only the parts the original skins colour glow (the Nightmare's ember mane,
     * tail, hooves and red eyes; the Endersteed's purple eyes), the body stays black.
     */
    static final class GlowHorseRenderer extends AbstractHorseRenderer<Horse, HorseModel<Horse>> {
        GlowHorseRenderer(EntityRendererProvider.Context context, String mask, float flicker) {
            super(context, new HorseModel<>(context.bakeLayer(ModelLayers.HORSE)), 1.1F);
            addLayer(new HorseArmorLayer(this, context.getModelSet()));
            addLayer(new AuraLayer(this, SpeciesClient.tex(mask), flicker));
        }

        @Override
        public ResourceLocation getTextureLocation(Horse horse) {
            return BLACK_HORSE;
        }
    }

    static final class AuraLayer extends RenderLayer<Horse, HorseModel<Horse>> {
        private final ResourceLocation mask;
        private final float flicker;

        /** {@code mask}: black where nothing glows; {@code flicker}: how far the glow dips (0 = steady). */
        AuraLayer(RenderLayerParent<Horse, HorseModel<Horse>> parent, ResourceLocation mask, float flicker) {
            super(parent);
            this.mask = mask;
            this.flicker = flicker;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Horse horse, float limbSwing, float limbSwingAmount,
                           float partial, float ageInTicks, float netHeadYaw, float headPitch) {
            if (horse.isInvisible()) {
                return;
            }
            float level = 1.0F - flicker * (0.5F + 0.5F * (float) Math.sin(ageInTicks * 0.35F));
            VertexConsumer vc = buffers.getBuffer(RenderType.eyes(mask));
            // the eyes render type adds the colour: dim the colour itself, alpha does nothing in additive blending
            int v = (int) (255.0F * level);
            getParentModel().renderToBuffer(pose, vc, 0xF000F0, OverlayTexture.NO_OVERLAY, 0xFF000000 | (v << 16) | (v << 8) | v);
        }
    }
}
