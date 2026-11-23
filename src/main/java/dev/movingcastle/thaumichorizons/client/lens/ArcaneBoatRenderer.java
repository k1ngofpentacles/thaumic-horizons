package dev.movingcastle.thaumichorizons.client.lens;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.BoatModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.vehicle.Boat;
import org.joml.Quaternionf;

/** The vanilla oak-boat model (original: {@code RenderBoat} with its own texture) drawn with our own boat textures. */
public final class ArcaneBoatRenderer<T extends Boat> extends EntityRenderer<T> {
    private final ResourceLocation texture;
    private final BoatModel model;

    public ArcaneBoatRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        super(context);
        this.shadowRadius = 0.8F;
        this.texture = texture;
        this.model = new BoatModel(context.bakeLayer(ModelLayers.createBoatModelName(Boat.Type.OAK)));
    }

    @Override
    public void render(T boat, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0F, 0.375F, 0.0F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        float hurt = (float) boat.getHurtTime() - partial;
        float damage = Math.max(boat.getDamage() - partial, 0.0F);
        if (hurt > 0.0F) {
            pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurt) * hurt * damage / 10.0F * (float) boat.getHurtDir()));
        }
        float bubble = boat.getBubbleAngle(partial);
        if (!Mth.equal(bubble, 0.0F)) {
            pose.mulPose(new Quaternionf().setAngleAxis(bubble * (float) (Math.PI / 180.0), 1.0F, 0.0F, 1.0F));
        }
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.mulPose(Axis.YP.rotationDegrees(90.0F));
        this.model.setupAnim(boat, partial, 0.0F, -0.1F, 0.0F, 0.0F);
        VertexConsumer consumer = buffers.getBuffer(this.model.renderType(this.texture));
        this.model.renderToBuffer(pose, consumer, light, OverlayTexture.NO_OVERLAY);
        if (!boat.isUnderWater()) {
            this.model.waterPatch().render(pose, buffers.getBuffer(RenderType.waterMask()), light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
        super.render(boat, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T boat) {
        return this.texture;
    }
}
