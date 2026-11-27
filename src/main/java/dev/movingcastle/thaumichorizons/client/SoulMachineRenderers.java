package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumichorizons.soul.InspiratronBlockEntity;
import dev.movingcastle.thaumichorizons.soul.SoulBeaconBlockEntity;
import dev.movingcastle.thaumichorizons.soul.SoulSieveBlockEntity;
import dev.movingcastle.thaumichorizons.soul.SoulforgeBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Block entity renderers of the four soul machines (original TESRs, with the original models: {@link SoulModels}). */
public final class SoulMachineRenderers {
    private SoulMachineRenderers() {
    }

    // ---------------------------------------------------------------- shared drawing (also used for the items)
    public static void drawSieve(PoseStack pose, MultiBufferSource buffers, int light, float motionDegrees, boolean sand) {
        SoulModels.init();
        RenderType type = RenderType.entityCutoutNoCull(SoulModels.SIEVE_TEX);
        pose.pushPose();
        SoulModels.begin(pose);
        SoulModels.draw(SoulModels.sieveFrame, pose, buffers, type, light);
        float offset = 0.15625F * (Mth.cos(motionDegrees * Mth.DEG_TO_RAD) - 1.0F);
        pose.pushPose();
        pose.translate(0.0F, -offset, 0.0F);
        SoulModels.draw(SoulModels.sieveMoving, pose, buffers, type, light);
        SoulModels.draw(SoulModels.sieveOuter, pose, buffers, type, light);
        pose.popPose();
        if (sand) {
            SoulModels.draw(SoulModels.sieveSand, pose, buffers, type, light);
        }
        pose.popPose();
    }

    public static void drawBrain(PoseStack pose, MultiBufferSource buffers, int light, double x, double y, double z, float yawDegrees, float scale) {
        SoulModels.init();
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(yawDegrees));
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        if (SoulModels.HOST_BRAIN) {
            // the host BrainModel (13 x 7 x 14 px) at 0.6 of our scale, pivot at its brain part, as the host's JarBrainRenderer.poseBrain
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));   // XP 180 (above) then YP 180 = the host's ZP 180 flip
            float s = scale * 0.6F;
            pose.scale(s, s, s);
            pose.translate(0.0F, -0.9375F, 0.0F);
            var brainModel = SoulModels.hostBrain();
            brainModel.setupAnim(System.currentTimeMillis() / 50.0F, 0.0F);
            brainModel.root.render(pose, buffers.getBuffer(RenderType.entityCutout(SoulModels.HOST_BRAIN_TEX)), light,
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
        } else {
            pose.scale(scale, scale, scale);
            SoulModels.draw(SoulModels.brain, pose, buffers, RenderType.entityCutoutNoCull(SoulModels.BRAIN_TEX), light);
        }
        pose.popPose();
    }

    public static void drawInspiratron(PoseStack pose, MultiBufferSource buffers, int light, float yawDegrees, float bob) {
        SoulModels.init();
        pose.pushPose();
        SoulModels.begin(pose);
        SoulModels.draw(SoulModels.inspiratronBase, pose, buffers, RenderType.entityCutoutNoCull(SoulModels.INSPIRATRON_TEX), light);
        pose.popPose();
        drawBrain(pose, buffers, light, 0.5, 0.42 + bob, 0.5, yawDegrees, 0.6F);
        pose.pushPose();
        SoulModels.begin(pose);
        SoulModels.draw(SoulModels.inspiratronBrine, pose, buffers, com.leclowndu93150.thaumaturge.client.render.TTRenderTypes.entityTranslucentNoDepthWrite(SoulModels.BRINE_TEX), light);
        SoulModels.draw(SoulModels.inspiratronJar, pose, buffers, RenderType.entityTranslucent(SoulModels.INSPIRATRON_TEX), light);
        pose.popPose();
    }

    public static void drawSoulforge(PoseStack pose, MultiBufferSource buffers, int light, float spin, int souls, float time) {
        SoulModels.init();
        pose.pushPose();
        SoulModels.begin(pose);
        SoulModels.draw(SoulModels.soulforgeBody, pose, buffers, RenderType.entityCutoutNoCull(SoulModels.SOULFORGE_TEX), light);
        pose.popPose();
        drawBrain(pose, buffers, light, 0.3, 0.3, 0.5, spin, 0.55F);
        drawBrain(pose, buffers, light, 0.7, 0.3, 0.5, -spin, 0.55F);
        pose.pushPose();
        SoulModels.begin(pose);
        SoulModels.draw(SoulModels.soulforgeBrine, pose, buffers, com.leclowndu93150.thaumaturge.client.render.TTRenderTypes.entityTranslucentNoDepthWrite(SoulModels.FORGE_BRINE_TEX), light);
        pose.popPose();
        for (int i = 0; i < souls; i++) {
            float angle = time * 0.2F + i * Mth.TWO_PI / souls;
            float radius = 0.1F + 0.1F * Mth.cos(angle * 0.5F);
            pose.pushPose();
            pose.translate(0.5 + Mth.cos(angle) * radius, 0.85, 0.5 + Mth.sin(angle) * radius);
            SoulModels.soulQuad(pose, buffers, 0.12F, (SoulModels.soulFrame() + i) % 16L);
            pose.popPose();
        }
    }

    public static void drawBeacon(PoseStack pose, MultiBufferSource buffers, int light) {
        SoulModels.init();
        pose.pushPose();
        SoulModels.begin(pose);
        SoulModels.draw(SoulModels.beacon, pose, buffers, RenderType.entityCutoutNoCull(SoulModels.BEACON_TEX), light);
        pose.popPose();
    }

    // ---------------------------------------------------------------- Soul Sieve
    public static final class Sieve implements BlockEntityRenderer<SoulSieveBlockEntity> {
        public Sieve(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(SoulSieveBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            boolean running = be.extracting() && be.ticksLeft() > 0;
            long time = be.getLevel() == null ? 0L : be.getLevel().getGameTime();
            float motion = running ? (time % 360L) + partial : 0.0F;
            drawSieve(pose, buffers, light, motion, be.ticksLeft() > 0);
        }
    }

    // ---------------------------------------------------------------- Inspiratron
    public static final class Inspiratron implements BlockEntityRenderer<InspiratronBlockEntity> {
        public Inspiratron(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(InspiratronBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            long time = be.getLevel() == null ? 0L : be.getLevel().getGameTime();
            // the brain turns toward a player within 6 blocks (the original copied the enchanting table's book), else drifts
            BlockPos pos = be.getBlockPos();
            Player near = be.getLevel() == null ? null : be.getLevel().getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6.0, false);
            long steps = be.lastRender == 0 ? 1 : Math.min(5L, Math.max(0L, time - be.lastRender));
            for (long i = 0; i < steps; i++) {
                float target = near == null ? be.rota + 3.0F
                        : (float) (Mth.atan2(near.getX() - (pos.getX() + 0.5), near.getZ() - (pos.getZ() + 0.5)) * Mth.RAD_TO_DEG);
                be.rota += Mth.wrapDegrees(target - be.rota) * 0.12F;
            }
            be.lastRender = time;
            float bob = Mth.sin((time + partial) / 14.0F) * 0.03F + 0.03F;
            drawInspiratron(pose, buffers, light, be.rota, bob);
        }
    }

    // ---------------------------------------------------------------- Soulforge
    public static final class Soulforge implements BlockEntityRenderer<SoulforgeBlockEntity> {
        public Soulforge(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(SoulforgeBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            long time = be.getLevel() == null ? 0L : be.getLevel().getGameTime();
            boolean forging = be.forging();
            float t = time + partial;
            drawSoulforge(pose, buffers, light, t * (forging ? 12.0F : 2.0F), be.souls(), t);
            if (forging) {
                // original TileSoulforgeRender: a lightning ring at each top corner, facing the camera, scale 0.2 (half-size)
                int frame = LightningRing.frame(t, be.getBlockPos());
                for (int i = 0; i < 4; i++) {
                    pose.pushPose();
                    pose.translate((i & 1) == 0 ? 0.025 : 0.975, 0.75, (i & 2) == 0 ? 0.025 : 0.975);
                    LightningRing.draw(pose, buffers, 0.2F, frame);
                    pose.popPose();
                }
            }
        }
    }

    // ---------------------------------------------------------------- Soul Beacon
    public static final class Beacon implements BlockEntityRenderer<SoulBeaconBlockEntity> {
        private static final ResourceLocation BEAM = ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png");

        public Beacon(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(SoulBeaconBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            drawBeacon(pose, buffers, light);
            if (be.getLevel() == null) {
                return;
            }
            long time = be.getLevel().getGameTime();
            BlockPos pos = be.getBlockPos();
            if (!be.getLevel().canSeeSky(pos.above())) {
                be.firstSeen = -1L;
                return;
            }
            if (be.firstSeen < 0) {
                be.firstSeen = time;
            }
            float fade = Mth.clamp((time - be.firstSeen + partial) * 0.025F, 0.0F, 1.0F);
            int height = be.getLevel().getMaxBuildHeight() - pos.getY();
            pose.pushPose();
            pose.translate(0.0, 0.75, 0.0);
            BeaconRenderer.renderBeaconBeam(pose, buffers, BEAM, partial, 1.0F, time, 0, height, 0xFFFFFF, 0.2F * fade, 0.25F * fade);
            pose.popPose();
        }

        @Override
        public boolean shouldRenderOffScreen(SoulBeaconBlockEntity be) {
            return true;
        }

        @Override
        public int getViewDistance() {
            return 256;
        }

        @Override
        public AABB getRenderBoundingBox(SoulBeaconBlockEntity be) {
            BlockPos p = be.getBlockPos();
            return new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + 1, be.getLevel() == null ? p.getY() + 1 : be.getLevel().getMaxBuildHeight(), p.getZ() + 1);
        }
    }

    /** Used by the screens and the item renderer to avoid pulling the client class in common code. */
    public static Minecraft mc() {
        return Minecraft.getInstance();
    }
}
