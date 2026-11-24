package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudBolt;
import dev.movingcastle.thaumichorizons.registry.THPlanarBlocks;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LightningBoltRenderer;
import net.minecraft.world.entity.LightningBolt;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The planar clouds' client registration: the finite lightning bolt draws the vanilla bolt (128 blocks tall) squeezed to its synced length. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CloudClient {
    private CloudClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(THPlanarBlocks.CLOUD_BOLT.get(), FiniteBoltRenderer::new);
    }

    private static final class FiniteBoltRenderer extends LightningBoltRenderer {
        FiniteBoltRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public void render(LightningBolt bolt, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            if (bolt instanceof CloudBolt finite) {
                pose.scale(1.0F, finite.length() / 128.0F, 1.0F);
            }
            super.render(bolt, yaw, partial, pose, buffers, light);
            pose.popPose();
        }
    }
}
