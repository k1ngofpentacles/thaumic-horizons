package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumichorizons.entity.LostSoul;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The Lost Soul: a camera-facing quad of the soul strip, additive, full bright. Original bug 6 fixed: the original divided integers, so
 * the sheet never animated; the frame is now the entity's age modulo 16.
 */
public final class LostSoulRenderer extends EntityRenderer<LostSoul> {
    public LostSoulRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.0F;
    }

    @Override
    public void render(LostSoul soul, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0.0, soul.getBbHeight() / 2.0, 0.0);
        SoulModels.soulQuad(pose, buffers, 0.35F, soul.tickCount % 16);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(LostSoul soul) {
        return SoulModels.SOUL_TEX;
    }
}
