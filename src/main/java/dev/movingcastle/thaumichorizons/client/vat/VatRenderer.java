package dev.movingcastle.thaumichorizons.client.vat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.movingcastle.thaumichorizons.vat.VatBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what is in the vat (original {@code TileVatSlaveRender}): the occupant floating in the water with a slow bob (mode
 * 0) or fading in (mode 1, alpha (800-progress)/800), and a sample item floating when the vat is empty. Players are not
 * drawn. The water itself is the interior block's water fluid (decision J5).
 */
public final class VatRenderer implements BlockEntityRenderer<VatBlockEntity> {
    private final BlockEntityRendererProvider.Context context;

    public VatRenderer(BlockEntityRendererProvider.Context context) {
        this.context = context;
    }

    /** The occupant floats two blocks below the controller. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox(VatBlockEntity be) {
        var p = be.getBlockPos();
        return new net.minecraft.world.phys.AABB(p.getX() - 1, p.getY() - 3, p.getZ() - 1, p.getX() + 2, p.getY() + 1, p.getZ() + 2);
    }

    @Override
    public void render(VatBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) {
            return;
        }
        double ticks = be.getLevel().getGameTime() + partial;
        int inner = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().below());
        LivingEntity occupant = be.occupantPlayer() == null ? be.occupant(be.getLevel()) : null;
        if (occupant != null) {
            drawOccupant(be, occupant, partial, ticks, pose, buffers, inner);
        } else if (be.mode() == VatBlockEntity.MODE_REVIVAL || be.mode() == VatBlockEntity.MODE_STANDBY) {
            drawEffigy(be, ticks, pose, buffers, inner);
        } else if (!be.hasOccupant() && !be.inventory().getItem(0).isEmpty()) {
            ItemStack sample = be.inventory().getItem(0);
            pose.pushPose();
            pose.translate(0.5, -1.2 + 0.08 * Math.cos(ticks * 0.1), 0.5);
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) (ticks * 2.0 % 360.0)));
            pose.scale(1.6F, 1.6F, 1.6F);
            Minecraft.getInstance().getItemRenderer().renderStatic(sample, ItemDisplayContext.GROUND, inner, OverlayTexture.NO_OVERLAY,
                    pose, buffers, be.getLevel(), 0);
            pose.popPose();
        }
    }

    private static final ResourceLocation EFFIGY = ResourceLocation.fromNamespaceAndPath("thaumichorizons", "textures/model/corpseeffigy.png");
    private static final ResourceLocation EFFIGY_REVIVED = ResourceLocation.fromNamespaceAndPath("thaumichorizons",
            "textures/model/corpseeffigyrevived.png");
    private HumanoidModel<LivingEntity> biped;

    /** Modes 3 and 4 (original {@code TileVatSlaveRender}): the effigy's biped bobbing in the water, dull while reviving, lit once revived. */
    private void drawEffigy(VatBlockEntity be, double ticks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (biped == null) {
            biped = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 32).bakeRoot());
        }
        boolean revived = be.mode() == VatBlockEntity.MODE_STANDBY;
        pose.pushPose();
        pose.translate(0.5, -1.9 + 0.1 * Math.cos(ticks * 0.1), 0.5);
        pose.scale(-0.9F, -0.9F, 0.9F);
        pose.translate(0.0, -1.501, 0.0);
        biped.renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(revived ? EFFIGY_REVIVED : EFFIGY)), light,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private void drawOccupant(VatBlockEntity be, LivingEntity occupant, float partial, double ticks, PoseStack pose,
                              MultiBufferSource buffers, int light) {
        var dispatcher = context.getEntityRenderer();
        float scale = Math.min(1.0F, 1.8F / Math.max(0.1F, occupant.getBbHeight()));
        double bob = be.mode() == VatBlockEntity.MODE_INCARNATION ? 0.0 : 0.1 * Math.cos(ticks * 0.1);
        MultiBufferSource source = buffers;
        if (be.mode() == VatBlockEntity.MODE_INCARNATION && be.progress() > 0) {
            float alpha = Math.max(0.05F, (800 - Math.min(800, be.progress())) / 800.0F);
            @SuppressWarnings("unchecked")
            EntityRenderer<Entity> r = (EntityRenderer<Entity>) dispatcher.getRenderer(occupant);
            source = new Fade(buffers, r.getTextureLocation(occupant), alpha);
        }
        pose.pushPose();
        pose.translate(0.5, -1.9 + bob, 0.5);
        pose.scale(scale, scale, scale);
        dispatcher.setRenderShadow(false);
        dispatcher.render(occupant, 0.0, 0.0, 0.0, 0.0F, 0.0F, pose, source, light);
        dispatcher.setRenderShadow(Minecraft.getInstance().options.entityShadows().get());
        pose.popPose();
    }

    /** Sends the entity's body layers through a translucent type at a fixed alpha. */
    private record Fade(MultiBufferSource base, ResourceLocation texture, float alpha) implements MultiBufferSource {
        @Override
        public VertexConsumer getBuffer(RenderType type) {
            String name = type.toString();
            boolean body = name.contains("entity_cutout") || name.contains("entity_solid") || name.contains("entity_translucent");
            return body ? new Alpha(base.getBuffer(RenderType.entityTranslucent(texture)), alpha) : base.getBuffer(type);
        }
    }

    private record Alpha(VertexConsumer out, float alpha) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            out.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            out.setColor(r, g, b, Math.round(a * alpha));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            out.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            out.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            out.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            out.setNormal(x, y, z);
            return this;
        }
    }
}
