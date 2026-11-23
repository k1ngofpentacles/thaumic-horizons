package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumichorizons.jar.SoulJarBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.entity.Entity;

/**
 * Draws the jarred creature at a quarter of its size on the jar's floor, standing still (original: 1/4 scale, y + 0.01, no rotation);
 * a soul jar shows the soul wisp (the animated 16-frame strip, additive, full bright) hovering inside.
 */
public final class SoulJarRenderer implements BlockEntityRenderer<SoulJarBlockEntity> {
    public SoulJarRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SoulJarBlockEntity jar, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (jar.isSoul()) {
            pose.pushPose();
            pose.translate(0.5, 0.4, 0.5);
            SoulModels.soulQuad(pose, buffers, 0.2F, SoulModels.soulFrame());
            pose.popPose();
            return;
        }
        Entity entity = jar.clientEntity();
        if (entity == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0.01, 0.5);
        pose.scale(0.25F, 0.25F, 0.25F);
        Minecraft.getInstance().getEntityRenderDispatcher().render(entity, 0.0, 0.0, 0.0, 0.0F, 0.0F, pose, buffers, light);
        pose.popPose();
    }
}
