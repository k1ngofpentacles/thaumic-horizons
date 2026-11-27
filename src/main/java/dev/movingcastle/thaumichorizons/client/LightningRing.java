package dev.movingcastle.thaumichorizons.client;

import com.leclowndu93150.thaumaturge.client.render.TTRenderTypes;
import com.leclowndu93150.thaumaturge.client.render.aspect.ParticleTextures;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * The host's lightning ring (Thaumaturge {@code textures/effect/lightning_ring.png}: 16 frames stacked vertically, by reference) as a
 * camera-facing quad, as the original's {@code renderFacingQuad} drew its {@code ring.png} at the Soulforge and the Teleological Recombinator.
 * The original stepped the frame every 40 ms offset by the block's x (1.25 frames per tick); the host's ring is additive and full bright, where
 * the original blended alpha. Drawn by the block entity renderers only while the machine is working: nothing is drawn or ticked when idle.
 */
public final class LightningRing {
    private LightningRing() {
    }

    /** The frame for a block at {@code pos} (original: {@code nanoTime / 40 ms + x}, mod 16). */
    public static int frame(float gameTimePlusPartial, BlockPos pos) {
        return Math.floorMod((int) (gameTimePlusPartial * 1.25F) + pos.getX(), ParticleTextures.LIGHTNING_RING_FRAMES);
    }

    /** One ring, centred on the current pose origin, {@code half} blocks from the centre to an edge, white. */
    public static void draw(PoseStack pose, MultiBufferSource buffers, float half, int frame) {
        Quaternionf face = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        pose.pushPose();
        pose.mulPose(face);
        VertexConsumer vc = buffers.getBuffer(TTRenderTypes.entityAdditiveEmissive(ParticleTextures.LIGHTNING_RING));
        Matrix4f m = pose.last().pose();
        float v0 = Mth.clamp(frame, 0, 15) / 16.0F;
        float v1 = v0 + 1.0F / 16.0F;
        int light = 0xF000F0;
        vertex(vc, m, -half, -half, 0.0F, v1, light);
        vertex(vc, m, half, -half, 1.0F, v1, light);
        vertex(vc, m, half, half, 1.0F, v0, light);
        vertex(vc, m, -half, half, 0.0F, v0, light);
        pose.popPose();
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float u, float v, int light) {
        vc.addVertex(m, x, y, 0.0F).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
    }
}
