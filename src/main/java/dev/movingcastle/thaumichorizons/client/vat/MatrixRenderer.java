package dev.movingcastle.thaumichorizons.client.vat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.vat.VatBlockEntity;
import dev.movingcastle.thaumichorizons.vat.VatMatrixBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The Modified Runic Matrix (original {@code TileVatMatrixRender}): eight small cubes round the centre that turn with the
 * ritual's wind-up and jitter with its instability, under a pulsing purple glow of the same cubes. The cubes use the host arcane stone by reference; the glow texture is our own,
 * not Thaumcraft's {@code infuser.png}.
 */
public final class MatrixRenderer implements BlockEntityRenderer<VatMatrixBlockEntity> {
    private static final ResourceLocation CUBE = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/block/arcane_stone_1.png");
    private static final ResourceLocation GLOW = ThaumicHorizons.id("textures/block/matrix_glow.png");
    private static final float HALF = 0.13F;
    private static final float OFFSET = 0.25F;

    public MatrixRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(VatMatrixBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) {
            return;
        }
        int instability = 0;
        int craft = 0;
        if (be.getLevel().getBlockEntity(be.getBlockPos().below()) instanceof VatBlockEntity vat) {
            instability = vat.ritualInstability();
            craft = vat.ritualCraftCount();
        }
        float ticks = be.ticks + partial;
        float startUp = be.startUp;
        float jitter = Math.min(6.0F, 1.0F + instability * 0.66F * Math.min(craft, 50) / 50.0F);
        float spin = ticks % 360.0F * startUp;
        float pulse = 0.5F + 0.3F * Mth.sin(ticks * 0.15F);

        // Two passes, one buffer each: asking the buffer source for a second render type ends the first builder.
        for (int pass = 0; pass < 2; pass++) {
            RandomSource rand = RandomSource.create(be.getBlockPos().asLong() + (long) (ticks * 3.0F));
            VertexConsumer vc = buffers.getBuffer(pass == 0 ? RenderType.entityCutoutNoCull(CUBE) : RenderType.entityTranslucentEmissive(GLOW));
            pose.pushPose();
            pose.translate(0.5, 0.45, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(spin));
            for (int i = 0; i < 8; i++) {
                float x = ((i & 1) == 0 ? -OFFSET : OFFSET);
                float y = ((i & 2) == 0 ? -OFFSET : OFFSET);
                float z = ((i & 4) == 0 ? -OFFSET : OFFSET);
                float amp = startUp > 0.0F ? 0.012F * jitter * (0.4F + startUp) : 0.0F;
                pose.pushPose();
                pose.translate(x + (rand.nextFloat() - 0.5F) * amp, y + (rand.nextFloat() - 0.5F) * amp, z + (rand.nextFloat() - 0.5F) * amp);
                if (pass == 0) {
                    cube(pose.last(), vc, HALF, LightTexture.FULL_BRIGHT, 255, 255, 255, 255);
                } else {
                    cube(pose.last(), vc, HALF * 1.35F, LightTexture.FULL_BRIGHT, 204, 26, 255, (int) (255 * pulse));
                }
                pose.popPose();
            }
            pose.popPose();
        }
    }

    private static void cube(PoseStack.Pose p, VertexConsumer vc, float h, int light, int r, int g, int b, int a) {
        // +z, -z, +x, -x, +y, -y
        quad(p, vc, light, r, g, b, a, 0, 0, 1, -h, -h, h, h, -h, h, h, h, h, -h, h, h);
        quad(p, vc, light, r, g, b, a, 0, 0, -1, h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h);
        quad(p, vc, light, r, g, b, a, 1, 0, 0, h, -h, h, h, -h, -h, h, h, -h, h, h, h);
        quad(p, vc, light, r, g, b, a, -1, 0, 0, -h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h);
        quad(p, vc, light, r, g, b, a, 0, 1, 0, -h, h, h, h, h, h, h, h, -h, -h, h, -h);
        quad(p, vc, light, r, g, b, a, 0, -1, 0, -h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h);
    }

    private static void quad(PoseStack.Pose p, VertexConsumer vc, int light, int r, int g, int b, int a, float nx, float ny, float nz,
                             float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3) {
        vertex(p, vc, x0, y0, z0, 0, 1, light, r, g, b, a, nx, ny, nz);
        vertex(p, vc, x1, y1, z1, 1, 1, light, r, g, b, a, nx, ny, nz);
        vertex(p, vc, x2, y2, z2, 1, 0, light, r, g, b, a, nx, ny, nz);
        vertex(p, vc, x3, y3, z3, 0, 0, light, r, g, b, a, nx, ny, nz);
    }

    private static void vertex(PoseStack.Pose p, VertexConsumer vc, float x, float y, float z, float u, float v, int light, int r, int g, int b, int a,
                               float nx, float ny, float nz) {
        vc.addVertex(p, x, y, z).setColor(r, g, b, a).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, nx, ny, nz);
    }

    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(VatMatrixBlockEntity be) {
        return new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(1.0);
    }
}
