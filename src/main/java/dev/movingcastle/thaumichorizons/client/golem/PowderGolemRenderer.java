package dev.movingcastle.thaumichorizons.client.golem;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.golem.CopperGolemRig;
import com.leclowndu93150.thaumaturge.client.golem.GolemRenderState;
import com.leclowndu93150.thaumaturge.content.golem.GolemProperties;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.golem.EntityPowderGolem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Draws a powder golem as six scaled copies of its block (head, torso, two arms, two legs) through the block renderer, so every block
 * shows its own faces, tints and animation with no texture building (host facts 3, option 1). The original's eye pixels go on the
 * head's front and a crack overlay fades in as the golem is hurt (original: alpha = 1 - health share).
 */
public final class PowderGolemRenderer extends EntityRenderer<EntityPowderGolem> {
    private static final ResourceLocation EYES = ThaumicHorizons.id("textures/entity/golem_eyes.png");
    private static final ResourceLocation DAMAGE = ThaumicHorizons.id("textures/entity/golem_damage.png");
    /** The voidling's skin (black eyes painted on it, no glowing eyes layer; user 2026-11-27): the host copper golem's, recoloured to the voidling's palette (tools/gen_h7_voidling_skin.py). */
    private static final ResourceLocation VOID = ThaumicHorizons.id("textures/entity/golem_void.png");
    private final BlockRenderDispatcher blocks;
    /** The host's golem rig (Thaumaturge's {@code CopperGolemRig}, layer {@code TTModelLayers.GOLEM}) that draws the voidling. */
    private final CopperGolemRig rig;
    /** The host's default build (walking legs, no accessories) the rig animates against. */
    private final GolemRenderState voidState = new GolemRenderState();

    public PowderGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
        this.rig = new CopperGolemRig(context.bakeLayer(TTModelLayers.GOLEM));
        this.voidState.props = GolemProperties.createDefault();
        this.shadowRadius = 0.3F;
    }

    /** The voidling: the host rig posed as the host's GolemRenderer.render does, with the host's walk, idle, head and attack animation. */
    private void renderVoidling(EntityPowderGolem golem, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        GolemRenderState s = this.voidState;
        float body = Mth.rotLerp(partial, golem.yBodyRotO, golem.yBodyRot);
        s.ageInTicks = golem.tickCount + partial;
        s.lightCoords = light;
        s.bodyRot = body;
        s.headYawDelta = Mth.rotLerp(partial, golem.yHeadRotO, golem.yHeadRot) - body;
        s.pitch = Mth.lerp(partial, golem.xRotO, golem.getXRot());
        s.walkPos = golem.walkAnimation.position(partial);
        s.walkSpeed = Math.min(1.0F, golem.walkAnimation.speed(partial));
        s.attackTime = golem.getAttackAnim(partial);
        s.holdingItem = false;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - body));
        pose.scale(-0.6F, -0.6F, 0.6F);
        pose.translate(0.0F, -1.5F, 0.0F);
        this.rig.setupAnim(s);
        int overlay = LivingEntityRenderer.getOverlayCoords(golem, 0.0F);
        this.rig.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(VOID)), light, overlay, -1);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(EntityPowderGolem entity) {
        return EYES;
    }

    @Override
    public void render(EntityPowderGolem golem, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (golem.isVoid()) {
            renderVoidling(golem, partial, pose, buffers, light);
            super.render(golem, yaw, partial, pose, buffers, light);
            return;
        }
        BlockState state = golem.getBlockState();
        float body = Mth.rotLerp(partial, golem.yBodyRotO, golem.yBodyRot);
        float limbPos = golem.walkAnimation.position(partial);
        float limbAmount = Math.min(1.0F, golem.walkAnimation.speed(partial));
        float swing = Mth.cos(limbPos * 0.6662F) * 1.2F * limbAmount;
        float attack = golem.getAttackAnim(partial);
        float punch = Mth.sin(attack * (float) Math.PI) * 1.6F;
        int overlay = LivingEntityRenderer.getOverlayCoords(golem, 0.0F);
        float damage = 1.0F - Mth.clamp(golem.getHealth() / golem.getMaxHealth(), 0.0F, 1.0F);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - body));
        // sizes and pivots in sixteenths of a block, y up from the feet, the golem faces -z
        //   pivot x, pivot y, size w h d, box centre above (+) or below (-) the pivot, swing about x
        limb(pose, buffers, state, -1.5F, 5.0F, 2.6F, 5.0F, 2.6F, -2.5F, swing, light, overlay, damage);              // legs
        limb(pose, buffers, state, 1.5F, 5.0F, 2.6F, 5.0F, 2.6F, -2.5F, -swing, light, overlay, damage);
        limb(pose, buffers, state, 0.0F, 5.0F, 6.0F, 5.0F, 3.6F, 2.5F, 0.0F, light, overlay, damage);                 // torso
        limb(pose, buffers, state, -4.1F, 10.0F, 2.2F, 5.0F, 2.2F, -2.5F, -swing + punch, light, overlay, damage);    // arms
        limb(pose, buffers, state, 4.1F, 10.0F, 2.2F, 5.0F, 2.2F, -2.5F, swing + punch, light, overlay, damage);
        head(pose, buffers, state, light, overlay, damage, golem);
        pose.popPose();
        super.render(golem, yaw, partial, pose, buffers, light);
    }

    /**
     * One limb or the torso: pivot at ({@code px}, {@code py}), a box {@code w x h x d} whose centre is {@code centre} sixteenths above
     * the pivot (negative: hanging from it), swung by {@code angle} radians about x (positive swings forward).
     */
    private void limb(PoseStack pose, MultiBufferSource buffers, BlockState state, float px, float py, float w, float h, float d, float centre,
                      float angle, int light, int overlay, float damage) {
        pose.pushPose();
        pose.translate(px / 16.0F, py / 16.0F, 0.0F);
        if (angle != 0.0F) {
            pose.mulPose(Axis.XP.rotation(angle));
        }
        pose.translate(0.0F, centre / 16.0F, 0.0F);
        box(pose, buffers, state, w, h, d, light, overlay, damage);
        pose.popPose();
    }

    private void head(PoseStack pose, MultiBufferSource buffers, BlockState state, int light, int overlay, float damage, EntityPowderGolem golem) {
        pose.pushPose();
        pose.translate(0.0F, 12.2F / 16.0F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.clamp(golem.getYHeadRot() - golem.yBodyRot, -40.0F, 40.0F) * -1.0F));
        box(pose, buffers, state, 4.4F, 4.4F, 4.4F, light, overlay, damage);
        // the eyes: two small dark patches on the front face (-z), just proud of it
        {
            VertexConsumer eyes = buffers.getBuffer(RenderType.entityCutoutNoCull(EYES));
            PoseStack.Pose p = pose.last();
            quad(eyes, p, -1.5F, 0.3F, 1.0F, 1.0F, light, overlay);
            quad(eyes, p, 0.5F, 0.3F, 1.0F, 1.0F, light, overlay);
        }
        pose.popPose();
    }

    /** A block scaled to {@code w x h x d} sixteenths, centred on the current origin, with the crack overlay when damaged. */
    private void box(PoseStack pose, MultiBufferSource buffers, BlockState state, float w, float h, float d, int light, int overlay, float damage) {
        pose.pushPose();
        pose.scale(w / 16.0F, h / 16.0F, d / 16.0F);
        pose.translate(-0.5F, -0.5F, -0.5F);
        blocks.renderSingleBlock(state, pose, buffers, light, overlay);
        pose.popPose();
        if (damage > 0.05F) {
            VertexConsumer cracks = buffers.getBuffer(RenderType.entityTranslucent(DAMAGE));
            shell(cracks, pose.last(), w / 32.0F + 0.003F, h / 32.0F + 0.003F, d / 32.0F + 0.003F, damage, light, overlay);
        }
    }

    /** Eye quad on the head's front face: x from the centre, y from the centre, size in sixteenths (the head front is at z = -2.2). */
    private static void quad(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float w, float h, int light, int overlay) {
        float s = 1.0F / 16.0F;
        float z = -2.21F * s;
        float x0 = x * s, x1 = (x + w) * s, y0 = y * s, y1 = (y + h) * s;
        vertex(vc, pose, x0, y1, z, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 1.0F, light, overlay);
        vertex(vc, pose, x1, y1, z, 1.0F, 0.0F, 0.0F, 0.0F, -1.0F, 1.0F, light, overlay);
        vertex(vc, pose, x1, y0, z, 1.0F, 1.0F, 0.0F, 0.0F, -1.0F, 1.0F, light, overlay);
        vertex(vc, pose, x0, y0, z, 0.0F, 1.0F, 0.0F, 0.0F, -1.0F, 1.0F, light, overlay);
    }

    /** Six faces of a box with half sizes hx, hy, hz around the origin, the whole texture on each face. */
    private static void shell(VertexConsumer vc, PoseStack.Pose pose, float hx, float hy, float hz, float alpha, int light, int overlay) {
        face(vc, pose, -hx, hy, -hz, hx, hy, -hz, hx, -hy, -hz, -hx, -hy, -hz, 0, 0, -1, alpha, light, overlay);   // front
        face(vc, pose, hx, hy, hz, -hx, hy, hz, -hx, -hy, hz, hx, -hy, hz, 0, 0, 1, alpha, light, overlay);        // back
        face(vc, pose, hx, hy, -hz, hx, hy, hz, hx, -hy, hz, hx, -hy, -hz, 1, 0, 0, alpha, light, overlay);        // sides
        face(vc, pose, -hx, hy, hz, -hx, hy, -hz, -hx, -hy, -hz, -hx, -hy, hz, -1, 0, 0, alpha, light, overlay);
        face(vc, pose, -hx, hy, hz, hx, hy, hz, hx, hy, -hz, -hx, hy, -hz, 0, 1, 0, alpha, light, overlay);        // top
        face(vc, pose, -hx, -hy, -hz, hx, -hy, -hz, hx, -hy, hz, -hx, -hy, hz, 0, -1, 0, alpha, light, overlay);   // bottom
    }

    private static void face(VertexConsumer vc, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2,
                             float z2, float x3, float y3, float z3, float nx, float ny, float nz, float alpha, int light, int overlay) {
        vertex(vc, pose, x0, y0, z0, 0.0F, 0.0F, nx, ny, nz, alpha, light, overlay);
        vertex(vc, pose, x1, y1, z1, 1.0F, 0.0F, nx, ny, nz, alpha, light, overlay);
        vertex(vc, pose, x2, y2, z2, 1.0F, 1.0F, nx, ny, nz, alpha, light, overlay);
        vertex(vc, pose, x3, y3, z3, 0.0F, 1.0F, nx, ny, nz, alpha, light, overlay);
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float y, float z, float u, float v, float nx, float ny, float nz,
                               float alpha, int light, int overlay) {
        Matrix4f m = pose.pose();
        vc.addVertex(m, x, y, z).setColor(1.0F, 1.0F, 1.0F, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
