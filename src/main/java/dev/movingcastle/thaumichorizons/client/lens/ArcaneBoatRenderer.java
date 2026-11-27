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
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.entity.vehicle.Boat;
import javax.annotation.Nullable;
import org.joml.Quaternionf;

/**
 * The vanilla boat model (original: {@code RenderBoat} with its own recoloured plank texture) drawn with a vanilla boat texture,
 * referenced and tinted to the original texture's mean colour. The Thaumium Boat adds a second pass with our own blue rune
 * sheet (user decision D1, {@code docs/design/h3-look-decisions.md}); a tint cannot draw the original's rune.
 */
public final class ArcaneBoatRenderer<T extends Boat> extends EntityRenderer<T> {
    /** Spruce boat x this = the mean of the original {@code boatgreatwood.png} (67, 52, 47): a dark, greyed brown. */
    public static final int GREATWOOD_TINT = 0xFF959DF5;
    /** Cherry boat x this = the original {@code boatthaumium.png} hull (mean 69, 55, 97, lit sides lighter): thaumium purple. */
    public static final int THAUMIUM_TINT = 0xFF5E5298;

    private final ResourceLocation texture;
    private final int tint;
    private final BoatModel model;
    @Nullable
    private final ResourceLocation overlay;

    /** {@code overlay}: an untinted sheet on the boat UV drawn over the hull (the Thaumium Boat's runes), or null. */
    public ArcaneBoatRenderer(EntityRendererProvider.Context context, Boat.Type skin, int tint, @Nullable ResourceLocation overlay) {
        super(context);
        this.shadowRadius = 0.8F;
        this.texture = ResourceLocation.withDefaultNamespace("textures/entity/boat/" + skin.getName() + ".png");
        this.tint = tint;
        this.overlay = overlay;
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
        this.model.renderToBuffer(pose, consumer, light, OverlayTexture.NO_OVERLAY, this.tint);
        float lava = lavaSurface(boat, partial);
        if (!Float.isNaN(lava)) {
            // Lava is drawn solid, before entities, so the depth-only water mask cannot hide it inside the hull (the hull floor
            // sits below the surface, as on water). Draw the mask's slab as a deck instead, its top just above the lava.
            pose.pushPose();
            pose.translate(0.0F, PATCH_TOP - (lava + 0.02F), 0.0F);
            this.model.waterPatch().render(pose, consumer, light, OverlayTexture.NO_OVERLAY, this.tint);
            pose.popPose();
        }
        if (this.overlay != null) {
            // second pass, untinted: our own rune sheet on the same boxes (after the last use of the hull's buffer)
            this.model.renderToBuffer(pose, buffers.getBuffer(this.model.renderType(this.overlay)), light, OverlayTexture.NO_OVERLAY);
        }
        if (Float.isNaN(lava) && !boat.isUnderWater()) {
            this.model.waterPatch().render(pose, buffers.getBuffer(RenderType.waterMask()), light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
        super.render(boat, yaw, partial, pose, buffers, light);
    }

    /** Height of the top of the vanilla water patch above the boat's feet (the rim), and of the hull floor. */
    private static final float PATCH_TOP = 0.5625F;
    private static final float FLOOR_TOP = 0.1875F;

    /** The lava surface above the boat's feet when it floats in lava with the surface inside the hull, else NaN. */
    private static float lavaSurface(Boat boat, float partial) {
        BlockPos pos = boat.blockPosition();
        FluidState fluid = boat.level().getFluidState(pos);
        if (!fluid.is(FluidTags.LAVA)) {
            return Float.NaN;
        }
        float surface = (float) (pos.getY() + fluid.getHeight(boat.level(), pos) - Mth.lerp(partial, boat.yo, boat.getY()));
        return surface > FLOOR_TOP && surface < PATCH_TOP - 0.02F ? surface : Float.NaN;
    }

    @Override
    public ResourceLocation getTextureLocation(T boat) {
        return this.texture;
    }
}
