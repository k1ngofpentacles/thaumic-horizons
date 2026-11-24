package dev.movingcastle.thaumichorizons.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudControllers;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudKind;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudRules;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The planar clouds' rain (original {@code TileCloudRender}), drawn from the columns the server synced instead of one tile renderer and one ray trace per
 * cloud: four scrolling quads, one block wide, from the cloud's underside to the top of the block below, in the original's textures, tints and additive
 * blend ({@code glBlendFunc(SRC_ALPHA, ONE)}). Plasma Clouds use the ember rain, a cold biome the vanilla snow. Only columns within 64 blocks are drawn,
 * and only while the overworld rains.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, value = Dist.CLIENT)
public final class CloudRainRenderer extends RenderType {
    private static final ResourceLocation RAIN = ThaumicHorizons.id("textures/environment/rain.png");
    private static final ResourceLocation EMBERS = ThaumicHorizons.id("textures/environment/firerain.png");
    private static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("textures/environment/snow.png");
    private static final double RANGE = 64.0;

    private CloudRainRenderer() {
        super("th_unused", DefaultVertexFormat.POSITION, VertexFormat.Mode.QUADS, 256, false, false, () -> {
        }, () -> {
        });
    }

    private static final Function<ResourceLocation, RenderType> TYPE = Util.memoize(texture -> RenderType.create("th_cloud_rain",
            DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(texture, false, false))
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || !CloudControllers.raining(level)) {
            return;
        }
        Map<Long, int[]> chunks = level.getExistingDataOrNull(CloudControllers.COLUMNS.get());
        if (chunks == null || chunks.isEmpty()) {
            return;
        }
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        PoseStack pose = event.getPoseStack();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long time = level.getGameTime();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean drew = false;
        Iterator<Map.Entry<Long, int[]>> it = chunks.entrySet().iterator();
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        while (it.hasNext()) {
            Map.Entry<Long, int[]> e = it.next();
            int cx = ChunkPos.getX(e.getKey());
            int cz = ChunkPos.getZ(e.getKey());
            if (!level.getChunkSource().hasChunk(cx, cz)) {
                it.remove();
                continue;
            }
            double mx = (cx << 4) + 8 - cam.x;
            double mz = (cz << 4) + 8 - cam.z;
            if (mx * mx + mz * mz > (RANGE + 12) * (RANGE + 12)) {
                continue;
            }
            for (int v : e.getValue()) {
                int x = (cx << 4) + CloudRules.packedX(v);
                int z = (cz << 4) + CloudRules.packedZ(v);
                int y = CloudRules.packedY(v);
                int down = CloudRules.packedDown(v);
                double dx = x + 0.5 - cam.x;
                double dz = z + 0.5 - cam.z;
                if (dx * dx + dz * dz > RANGE * RANGE) {
                    continue;
                }
                CloudKind kind = CloudKind.values()[CloudRules.packedKind(v)];
                boolean cold = kind != CloudKind.PLASMA && level.getBiome(mp.set(x, y, z)).value().coldEnoughToSnow(mp);
                ResourceLocation texture = kind == CloudKind.PLASMA ? EMBERS : cold ? SNOW : RAIN;
                VertexConsumer out = buffers.getBuffer(TYPE.apply(texture));
                pose.pushPose();
                pose.translate(x - cam.x, y - cam.y, z - cam.z);
                column(out, pose.last().pose(), kind.tint(), down, (float) time + partial + x + 16.0F * z);
                pose.popPose();
                drew = true;
            }
        }
        if (drew) {
            buffers.endBatch(TYPE.apply(RAIN));
            buffers.endBatch(TYPE.apply(EMBERS));
            buffers.endBatch(TYPE.apply(SNOW));
        }
    }

    /** The original's four quads of one column, {@code down - 1} tall, hanging from the cloud's underside, scrolled by {@code f2}. */
    private static void column(VertexConsumer out, Matrix4f m, int tint, int down, float f2) {
        float f3 = -f2 * 0.2F - Mth.floor(-f2 * 0.1F);
        float h = down - 1;
        float v0 = -1.0F + f3;
        float v1 = down / 4.0F + v0;
        int r = tint >> 16 & 255;
        int g = tint >> 8 & 255;
        int b = tint & 255;
        quad(out, m, r, g, b, 0, 0, 1, 0, h, v0, v1);
        quad(out, m, r, g, b, 1, 1, 0, 1, h, v0, v1);
        quad(out, m, r, g, b, 1, 0, 1, 1, h, v0, v1);
        quad(out, m, r, g, b, 0, 1, 0, 0, h, v0, v1);
    }

    /** One vertical quad from {@code (x0, z0)} to {@code (x1, z1)}: u runs 1 to 0, v from the top to the bottom of the column. */
    private static void quad(VertexConsumer out, Matrix4f m, int r, int g, int b, float x0, float z0, float x1, float z1, float h, float v0, float v1) {
        out.addVertex(m, x0, -h, z0).setUv(1.0F, v1).setColor(r, g, b, 255);
        out.addVertex(m, x0, 0.0F, z0).setUv(1.0F, v0).setColor(r, g, b, 255);
        out.addVertex(m, x1, 0.0F, z1).setUv(0.0F, v0).setColor(r, g, b, 255);
        out.addVertex(m, x1, -h, z1).setUv(0.0F, v1).setColor(r, g, b, 255);
    }
}
