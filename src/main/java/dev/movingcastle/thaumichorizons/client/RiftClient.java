package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.PlanarMath;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** The planar rift: a camera-facing void disc with a bright rim and a counter-turning halo, full bright; stable is calm blue, hungry flickers red. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RiftClient {
    private static final ResourceLocation TEX = ThaumicHorizons.id("textures/misc/rift.png");

    private RiftClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(THPlanar.RIFT_BE.get(), RiftRenderer::new);
    }

    private static final class RiftRenderer implements BlockEntityRenderer<RiftBlockEntity> {
        RiftRenderer(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public AABB getRenderBoundingBox(RiftBlockEntity be) {
            return new AABB(be.getBlockPos()).inflate(2.0);
        }

        @Override
        public void render(RiftBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            float t = (be.getLevel() == null ? 0L : be.getLevel().getGameTime()) + partial;
            float grow = Mth.clamp((be.visualCount + partial) / PlanarMath.GROWN, 0.0F, 1.0F);
            boolean hungry = !be.isCheat() && be.clientBeams < PlanarMath.HOLD_BEAMS;
            float collapse = be.clientCollapsing ? Mth.clamp((be.visualCount - PlanarMath.GROWN) / (float) PlanarMath.COLLAPSE_TICKS, 0.0F, 1.0F) : 0.0F;
            float size = (0.18F + 0.32F * grow) * (1.0F - collapse * 0.8F) * (1.0F + 0.06F * Mth.sin(t / 3.0F));
            int r;
            int g;
            int b;
            if (hungry) {
                float flick = 0.75F + 0.25F * Mth.sin(t * 0.9F);
                r = 255;
                g = (int) (110 * flick);
                b = (int) (120 * flick);
            } else {
                r = 150;
                g = 200;
                b = 255;
            }
            if (be.clientCollapsing) {
                r = 255;
                g = 255;
                b = 255;
            }
            Quaternionf face = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEX));
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(face);
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(t * 4.0F));
            quad(pose, vc, size, r, g, b, 255);
            pose.popPose();
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(-t * 2.5F));
            pose.translate(0.0, 0.0, -0.01);
            quad(pose, vc, size * 1.6F, r, g, b, 130);
            pose.popPose();
            pose.popPose();
        }

        private static void quad(PoseStack pose, VertexConsumer vc, float half, int r, int g, int b, int a) {
            Matrix4f m = pose.last().pose();
            int light = 0xF000F0;
            vc.addVertex(m, -half, -half, 0).setColor(r, g, b, a).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
            vc.addVertex(m, half, -half, 0).setColor(r, g, b, a).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
            vc.addVertex(m, half, half, 0).setColor(r, g, b, a).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
            vc.addVertex(m, -half, half, 0).setColor(r, g, b, a).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        }
    }
}
