package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the soul machine items with their block models, and the Corpse Effigy as the original's upright biped (texture {@code corpseeffigy.png}). */
public final class SoulItemRenderer extends BlockEntityWithoutLevelRenderer {
    public static final ResourceLocation EFFIGY = ThaumicHorizons.id("textures/model/corpseeffigy.png");
    public static final SoulItemRenderer INSTANCE = new SoulItemRenderer();
    private HumanoidModel<LivingEntity> biped;

    private SoulItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    /** The legacy 64 x 32 biped (also for the vat's effigy, vat cycle). */
    public HumanoidModel<LivingEntity> biped() {
        if (this.biped == null) {
            this.biped = new HumanoidModel<>(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 32).bakeRoot());
        }
        return this.biped;
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (stack.is(THItems.SOUL_SIEVE.get())) {
            SoulMachineRenderers.drawSieve(pose, buffers, light, 0.0F, false);
        } else if (stack.is(THItems.INSPIRATRON.get())) {
            SoulMachineRenderers.drawInspiratron(pose, buffers, light, 0.0F, 0.03F);
        } else if (stack.is(THItems.SOULFORGE.get())) {
            SoulMachineRenderers.drawSoulforge(pose, buffers, light, 0.0F, 1, System.currentTimeMillis() / 50.0F);
        } else if (stack.is(THItems.SOUL_BEACON.get())) {
            SoulMachineRenderers.drawBeacon(pose, buffers, light);
        } else if (stack.is(THItems.CORPSE_EFFIGY.get())) {
            pose.pushPose();
            pose.translate(0.5, 1.0, 0.5);
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.scale(0.5F, 0.5F, 0.5F);
            this.biped().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(EFFIGY)), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
