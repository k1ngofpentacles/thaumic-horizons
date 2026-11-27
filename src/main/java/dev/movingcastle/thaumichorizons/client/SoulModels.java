package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * The original soul machine models, rebuilt from the decompiled {@code ModelSoulSieve}, {@code ModelInspiratron},
 * {@code ModelSoulforge} and {@code ModelSoulBeacon} box tables (same offsets, sizes and texture offsets; each group keeps the texture
 * size the original gave it). The 1.7.10 renderers drew them upside down and flipped 180 degrees about X at (x + 0.5, y + 1.5,
 * z + 0.5): {@link #begin} does the same. The brain and the brine are drawn here with our own art (the originals were Thaumcraft's).
 */
public final class SoulModels {
    private SoulModels() {
    }

    /** One box: texture offset, model-space position, size. */
    public record Box(int u, int v, float x, float y, float z, int w, int h, int d) {
    }

    private static Box b(int u, int v, float x, float y, float z, int w, int h, int d) {
        return new Box(u, v, x, y, z, w, h, d);
    }

    /** Builds a baked part holding the boxes at the given texture size. */
    public static ModelPart build(int texW, int texH, Box... boxes) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        for (int i = 0; i < boxes.length; i++) {
            Box bx = boxes[i];
            root.addOrReplaceChild("b" + i, CubeListBuilder.create().texOffs(bx.u(), bx.v()).addBox(0.0F, 0.0F, 0.0F, bx.w(), bx.h(), bx.d()),
                    PartPose.offset(bx.x(), bx.y(), bx.z()));
        }
        return LayerDefinition.create(mesh, texW, texH).bakeRoot();
    }

    public static ResourceLocation tex(String name) {
        return ThaumicHorizons.id("textures/model/" + name + ".png");
    }

    /** The original's transform: block centre, up 1.5, flipped about X so model y runs down the block. */
    public static void begin(PoseStack pose) {
        pose.translate(0.5, 1.5, 0.5);
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
    }

    public static void draw(ModelPart part, PoseStack pose, MultiBufferSource buffers, RenderType type, int light) {
        part.render(pose, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
    }

    // ---------------------------------------------------------------- Soul Sieve (texture 128 x 64)
    public static final ResourceLocation SIEVE_TEX = tex("soulsieve");
    public static ModelPart sieveFrame;
    public static ModelPart sieveMoving;
    public static ModelPart sieveOuter;
    public static ModelPart sieveSand;

    // ---------------------------------------------------------------- others
    public static final ResourceLocation INSPIRATRON_TEX = tex("inspiratron");
    public static final ResourceLocation SOULFORGE_TEX = tex("soulforge");
    public static final ResourceLocation BEACON_TEX = tex("soulbeacon");
    public static final ResourceLocation BRAIN_TEX = tex("brain");
    /** Host jar brine (same box as inspiratronBrine), by reference. */
    public static final ResourceLocation BRINE_TEX = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/entity/jarbrine.png");
    /** The original Horizons jarbrine2.png (LGPL), for the Soulforge: its own, not Thaumcraft's. */
    public static final ResourceLocation FORGE_BRINE_TEX = tex("soulforge_brine");
    public static final ResourceLocation HOST_BRAIN_TEX = ResourceLocation.fromNamespaceAndPath("thaumaturge", "textures/entity/brain2.png");
    /** The host BrainModel with brain2.png, by reference (look pass, chief, 2026-11-27: kept); false brings back our own mesh (brain.png). */
    public static final boolean HOST_BRAIN = true;
    private static com.leclowndu93150.thaumaturge.client.model.entity.BrainModel hostBrain;

    /** The host brain, baked once from the entity model set (its layer is registered by Thaumaturge). */
    public static synchronized com.leclowndu93150.thaumaturge.client.model.entity.BrainModel hostBrain() {
        if (hostBrain == null) {
            hostBrain = new com.leclowndu93150.thaumaturge.client.model.entity.BrainModel(
                    Minecraft.getInstance().getEntityModels().bakeLayer(com.leclowndu93150.thaumaturge.client.entity.TTModelLayers.BRAIN));
        }
        return hostBrain;
    }
    public static ModelPart inspiratronJar;
    public static ModelPart inspiratronBase;
    public static ModelPart inspiratronBrine;
    public static ModelPart soulforgeBody;
    public static ModelPart soulforgeBrine;
    public static ModelPart beacon;
    public static ModelPart brain;

    /** Built lazily on the client (the baked parts need no registered layers). */
    public static synchronized void init() {
        if (sieveFrame != null) {
            return;
        }
        sieveFrame = build(64, 32,
                b(0, 0, -8, 8, 7, 16, 6, 1), b(0, 9, -8, 8, -8, 16, 6, 1), b(0, 44, 7, 8, -7, 1, 6, 14), b(0, 18, -8, 8, -7, 1, 6, 14),
                b(48, 0, -7, 13, -7, 14, 1, 14), b(32, 32, -4, 14, -4, 8, 6, 8), b(32, 18, -2, 20, -2, 4, 4, 4));
        sieveSand = build(64, 32, b(72, 16, -7, 10, -7, 14, 3, 14));
        sieveMoving = build(64, 32,
                b(64, 36, -1, 8, 2, 2, 1, 5), b(64, 36, -1, 8, -7, 2, 1, 5), b(48, 18, -7, 8, -1, 5, 1, 2), b(48, 18, 2, 8, -1, 5, 1, 2),
                b(36, 0, 1, 8, -1, 1, 1, 2), b(36, 0, -2, 8, -1, 1, 1, 2), b(32, 28, -2, 8, 1, 4, 1, 1), b(32, 28, -2, 8, -2, 4, 1, 1));
        sieveOuter = build(128, 64,
                b(62, 24, -5, 8, -5, 4, 1, 1), b(64, 32, -5, 8, -4, 1, 1, 3), b(62, 24, 1, 8, -5, 4, 1, 1), b(64, 32, 4, 8, -4, 1, 1, 3),
                b(64, 32, 4, 8, 1, 1, 1, 3), b(62, 24, 1, 8, 4, 4, 1, 1), b(62, 24, -5, 8, 4, 4, 1, 1), b(64, 32, -5, 8, 1, 1, 1, 3));
        inspiratronJar = build(64, 64, b(0, 0, -5, 11, -5, 10, 14, 10));
        inspiratronBase = build(64, 64, b(0, 39, -8, 23, -8, 16, 1, 16), b(0, 24, -6, 20, -6, 12, 3, 12), b(0, 24, -6, 10, -6, 12, 1, 12));
        inspiratronBrine = build(64, 32, b(0, 0, -4, 12, -4, 8, 11, 8));
        soulforgeBody = build(64, 64,
                b(0, 0, -8, 16, -8, 16, 8, 16), b(0, 24, -2.5F, 14, -2.5F, 5, 2, 5), b(0, 48, -5, 8, -5, 10, 6, 10),
                b(0, 31, -8, 12, -8, 1, 4, 1), b(0, 31, -8, 12, 7, 1, 4, 1), b(0, 31, 7, 12, 7, 1, 4, 1), b(0, 31, 7, 12, -8, 1, 4, 1));
        soulforgeBrine = build(64, 32, b(0, 0, -7, 17, -7, 14, 6, 14));
        beacon = build(64, 64,
                b(0, 23, -8, 23, -8, 16, 1, 16), b(0, 0, -6, 12, -6, 12, 11, 12),
                b(48, 0, 6, 12, -1, 2, 1, 2), b(48, 0, -8, 12, -1, 2, 1, 2), b(48, 0, -1, 12, -8, 2, 1, 2), b(48, 0, -1, 12, 6, 2, 1, 2),
                b(48, 8, -1, 8, -8, 2, 4, 1), b(48, 8, -1, 8, 7, 2, 4, 1), b(48, 16, 7, 8, -1, 1, 4, 2), b(48, 16, -8, 8, -1, 1, 4, 2),
                b(48, 48, 3, 8, -1, 4, 1, 2), b(48, 48, -7, 8, -1, 4, 1, 2), b(0, 48, -1, 8, -7, 2, 1, 4), b(0, 48, -1, 8, 3, 2, 1, 4));
        // our own brain: two lobes and a stem (the original used Thaumcraft's model)
        brain = build(32, 24,
                b(0, 0, -4.5F, -3, -3, 4, 3, 6), b(0, 9, 0.5F, -3, -3, 4, 3, 6), b(0, 18, -1, 0, -1, 2, 2, 2));
    }

    // ---------------------------------------------------------------- the soul sprite
    public static final ResourceLocation SOUL_TEX = ThaumicHorizons.id("textures/entity/soul.png");

    /** The soul wisp: a camera-facing quad of the 16-frame strip (frame = time / 40 ms), additive and full bright. */
    public static void soulQuad(PoseStack pose, MultiBufferSource buffers, float half, long frame) {
        Quaternionf face = Minecraft.getInstance().gameRenderer.getMainCamera().rotation();
        pose.pushPose();
        pose.mulPose(face);
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(SOUL_TEX));
        Matrix4f m = pose.last().pose();
        float u0 = frame / 16.0F;
        float u1 = (frame + 1) / 16.0F;
        int light = 0xF000F0;
        vc.addVertex(m, -half, -half, 0).setColor(255, 255, 255, 255).setUv(u0, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(m, half, -half, 0).setColor(255, 255, 255, 255).setUv(u1, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(m, half, half, 0).setColor(255, 255, 255, 255).setUv(u1, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        vc.addVertex(m, -half, half, 0).setColor(255, 255, 255, 255).setUv(u0, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 0, 1);
        pose.popPose();
    }

    /** Current soul frame, (time / 40 ms) mod 16. */
    public static long soulFrame() {
        return (System.currentTimeMillis() / 40L) % 16L;
    }
}
