package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.recombinator.RecombinatorBlockEntity;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The Teleological Recombinator's moving part: the pearl, a 4 x 4 x 4 box (the original {@code ModelRecombinator} "Pearl" part, same texture
 * cells) that bobs by {@code sin(t / 8) * 2} pixels while the device is warm and rests when it is not. The rest of the model is the baked block model.
 * The pearl glows once warmed up.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RecombinatorClient {
    private static final ResourceLocation TEX = ThaumicHorizons.id("textures/block/recombinator.png");
    private static final float TEX_SIZE = 64.0F;
    /** PROVISIONAL(chief look review): the ring's half-size in blocks (original renderFacingQuad scale 1.5). */
    private static final float RING_HALF = 0.75F;

    private RecombinatorClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(THPlanar.RECOMBINATOR_BE.get(), PearlRenderer::new);
    }

    private static final class PearlRenderer implements BlockEntityRenderer<RecombinatorBlockEntity> {
        PearlRenderer(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public net.minecraft.world.phys.AABB getRenderBoundingBox(RecombinatorBlockEntity be) {
            return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(RING_HALF);
        }

        @Override
        public void render(RecombinatorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            float t = (be.getLevel() == null ? 0L : be.getLevel().getGameTime()) + partial;
            float motion = Mth.sin(t / 8.0F) * 2.0F * be.warmth();
            if (be.isActive() && be.count() > 50) {
                light = LightTexture.pack(15, Math.max(15, LightTexture.sky(light)));
            }
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEX));
            // model pixels -> block pixels: x + 8, y - 8, z + 8 (the original translated by 0.5, -0.5, 0.5 and did not flip)
            box(vc, pose.last().pose(), 6.0F, 6.0F + motion, 6.0F, 4, 4, 4, 0, 20, light);
            if (be.isActive() && be.warmth() > 0.5F) {
                // original TileRecombinatorRender: a lightning ring (host texture, by reference), facing the camera. The original drew it
                // inside the block's own translate and then moved by the world position again, so the quad (half-size 1.5 at y + 1.5 +
                // 0.2 sin) landed at twice the camera's distance on the line through the block's centre: what players saw is a ring
                // 1.5 blocks across on the centre of the block, bobbing 0.1 (look pass, chief, 2026-11-27)
                pose.pushPose();
                pose.translate(0.5, 0.5 + 0.1 * Mth.sin(t / 8.0F), 0.5);
                LightningRing.draw(pose, buffers, RING_HALF, LightningRing.frame(t, be.getBlockPos()));
                pose.popPose();
            }
        }
    }

    /** The 1.7.10 ModelBox with mirror on: six quads, the same cells of the texture. Positions in block pixels. */
    private static void box(VertexConsumer vc, Matrix4f m, float ox, float oy, float oz, int w, int h, int d, int tx, int ty, int light) {
        float x1 = ox + w;
        float x2 = ox;
        float y1 = oy;
        float y2 = oy + h;
        float z1 = oz;
        float z2 = oz + d;
        float[] p7 = {x1, y1, z1};
        float[] p0 = {x2, y1, z1};
        float[] p1 = {x2, y2, z1};
        float[] p2 = {x1, y2, z1};
        float[] p3 = {x1, y1, z2};
        float[] p4 = {x2, y1, z2};
        float[] p5 = {x2, y2, z2};
        float[] p6 = {x1, y2, z2};
        float[] c = {ox + w / 2.0F, oy + h / 2.0F, oz + d / 2.0F};
        quad(vc, m, light, c, new float[][] {p4, p0, p1, p5}, tx + d + w, ty + d, tx + d + w + d, ty + d + h);
        quad(vc, m, light, c, new float[][] {p7, p3, p6, p2}, tx, ty + d, tx + d, ty + d + h);
        quad(vc, m, light, c, new float[][] {p4, p3, p7, p0}, tx + d, ty, tx + d + w, ty + d);
        quad(vc, m, light, c, new float[][] {p1, p2, p6, p5}, tx + d + w, ty, tx + d + w + w, ty + d);
        quad(vc, m, light, c, new float[][] {p0, p7, p2, p1}, tx + d, ty + d, tx + d + w, ty + d + h);
        quad(vc, m, light, c, new float[][] {p3, p4, p5, p6}, tx + d + w + d, ty + d, tx + d + w + d + w, ty + d + h);
    }

    private static void quad(VertexConsumer vc, Matrix4f m, int light, float[] centre, float[][] v, float u1, float v1, float u2, float v2) {
        float[][] uv = {{u2, v1}, {u1, v1}, {u1, v2}, {u2, v2}};
        // the face normal, pointing away from the box centre (the mirror reverses the winding; the render type does not cull)
        Vector3f a = new Vector3f(v[1][0] - v[0][0], v[1][1] - v[0][1], v[1][2] - v[0][2]);
        Vector3f b = new Vector3f(v[2][0] - v[0][0], v[2][1] - v[0][1], v[2][2] - v[0][2]);
        Vector3f n = a.cross(b, new Vector3f()).normalize();
        float fx = (v[0][0] + v[2][0]) / 2.0F - centre[0];
        float fy = (v[0][1] + v[2][1]) / 2.0F - centre[1];
        float fz = (v[0][2] + v[2][2]) / 2.0F - centre[2];
        if (n.x * fx + n.y * fy + n.z * fz < 0.0F) {
            n.negate();
        }
        for (int i = 0; i < 4; i++) {
            vc.addVertex(m, v[i][0] / 16.0F, v[i][1] / 16.0F, v[i][2] / 16.0F).setColor(255, 255, 255, 255).setUv(uv[i][0] / TEX_SIZE, uv[i][1] / TEX_SIZE)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
        }
    }
}
