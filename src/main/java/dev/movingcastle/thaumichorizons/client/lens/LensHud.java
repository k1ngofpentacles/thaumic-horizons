package dev.movingcastle.thaumichorizons.client.lens;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.client.render.aspect.AspectTagRenderer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.lens.LensType;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** One GUI layer for all the lens drawing: the Kirlian ripples and vortices, the Scholar's read-out and the lens wheel. */
public final class LensHud implements LayeredDraw.Layer {
    private static final ResourceLocation RIPPLE = ThaumicHorizons.id("textures/fx/ripple.png");
    private static final ResourceLocation VORTEX = ThaumicHorizons.id("textures/fx/vortex.png");
    private static final ResourceLocation WHEEL = ThaumicHorizons.id("textures/gui/lens_wheel.png");
    private static final int FX = 64;

    @Override
    public void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        float partial = delta.getGameTimeDeltaPartialTick(false);
        if (LensClient.lens == LensType.KIRLIAN && mc.options.getCameraType().isFirstPerson()) {
            kirlian(graphics, mc, partial);
        }
        if (LensClient.lens == LensType.SCHOLAR && LensClient.scanName != null) {
            scholar(graphics, mc);
        }
        if (LensClient.wheelOpen) {
            wheel(graphics, mc);
        }
    }

    // ---------------------------------------------------------------- Kirlian (original ItemLensAir.handleRender)
    private static void kirlian(GuiGraphics graphics, Minecraft mc, float partial) {
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera.getPosition();
        Vector3f look = camera.getLookVector();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        double tan = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        for (LivingEntity e : LensClient.kirlian) {
            if (e.isRemoved()) {
                continue;
            }
            Vec3 d = e.getPosition(partial).add(0, e.getBbHeight() / 2.0, 0).subtract(cam);
            double z = d.x * look.x + d.y * look.y + d.z * look.z;
            if (z <= 0.5) {
                continue;
            }
            double sx = d.x * left.x + d.y * left.y + d.z * left.z;
            double sy = d.x * up.x + d.y * up.y + d.z * up.z;
            double cx = w / 2.0 - sx / (z * tan * w / (double) h) * (w / 2.0);
            double cy = h / 2.0 - sy / (z * tan) * (h / 2.0);
            double dist = Math.sqrt(d.lengthSqr());
            double pxPerUnit = (h / 2.0) / (z * tan);
            double size = Math.min(e.getBbWidth(), e.getBbHeight()) * pxPerUnit * 1.6;
            if (LensClient.undead(e)) {
                float alpha = (float) Math.max(0.0, 0.5 - dist / 60.0);
                float angle = (e.tickCount % 360) + partial;
                quad(graphics, VORTEX, cx, cy, size * 2.0, angle, alpha);
                quad(graphics, VORTEX, cx, cy, size, -angle, alpha);
            } else {
                int n = (int) Math.min(4, 48.0 / dist + 1);
                float phase = (e.tickCount % 16) + partial;
                float alpha = (float) Math.max(0.0, 0.7 - dist / 40.0);
                for (int i = 0; i < n; i++) {
                    double ring = size * (((i * 16.0 / (n + 1)) + phase) % 16) / 12.0;
                    quad(graphics, RIPPLE, cx, cy, ring, 0.0F, alpha * (float) (1.0 - ring / (size * 1.4)));
                }
            }
        }
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static void quad(GuiGraphics graphics, ResourceLocation tex, double cx, double cy, double size, float angle, float alpha) {
        if (size < 2.0 || alpha <= 0.01F) {
            return;
        }
        var pose = graphics.pose();
        pose.pushPose();
        pose.translate(cx, cy, 0.0);
        pose.mulPose(Axis.ZP.rotationDegrees(angle));
        float s = (float) (size / FX);
        pose.scale(s, s, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0F, 1.0F, 1.0F, Mth.clamp(alpha, 0.0F, 1.0F));
        graphics.blit(tex, -FX / 2, -FX / 2, 0, 0, FX, FX, FX, FX);
        pose.popPose();
    }

    // ---------------------------------------------------------------- Scholar (original ItemLensOrderEntropy.handleRender)
    private static void scholar(GuiGraphics graphics, Minecraft mc) {
        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        Component name = LensClient.scanName;
        graphics.drawCenteredString(mc.font, name, w / 2, h / 2 - 16, 0xFFFFFF);
        if (LensClient.scanCount > 0) {
            int bar = 40;
            int filled = bar * LensClient.scanCount / LensClient.SCAN_TICKS;
            graphics.fill(w / 2 - bar / 2, h / 2 + 12, w / 2 + bar / 2, h / 2 + 15, 0x80000000);
            graphics.fill(w / 2 - bar / 2, h / 2 + 12, w / 2 - bar / 2 + filled, h / 2 + 15, 0xFFB070FF);
            return;
        }
        if (!LensClient.scanKnown || LensClient.scanAspects.isEmpty()) {
            return;
        }
        int perRow = 5;
        int rows = (LensClient.scanAspects.size() + perRow - 1) / perRow;
        for (int r = 0; r < rows; r++) {
            int inRow = Math.min(perRow, LensClient.scanAspects.size() - r * perRow);
            int x0 = w / 2 - (inRow * 18 - 2) / 2;
            for (int i = 0; i < inRow; i++) {
                AspectInstance a = LensClient.scanAspects.get(r * perRow + i);
                AspectTagRenderer.render(graphics, mc.font, x0 + i * 18, h / 2 + 16 + r * 18, a.aspect(), a.amount());
            }
        }
    }

    // ---------------------------------------------------------------- the lens wheel
    private static void wheel(GuiGraphics graphics, Minecraft mc) {
        int cx = graphics.guiWidth() / 2;
        int cy = graphics.guiHeight() / 2;
        RenderSystem.enableBlend();
        graphics.blit(WHEEL, cx - 48, cy - 48, 0, 0, 96, 96, 96, 96);
        int n = LensClient.options.size();
        double radius = 16 + 2.5 * n + 14;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            double x = cx + Math.sin(a) * radius;
            double y = cy - Math.cos(a) * radius;
            float scale = i == LensClient.hover ? 1.3F : 1.0F;
            var pose = graphics.pose();
            pose.pushPose();
            pose.translate(x, y, 0.0);
            pose.scale(scale, scale, 1.0F);
            graphics.renderItem(new ItemStack(LensClient.options.get(i).item()), -8, -8);
            pose.popPose();
        }
        if (LensClient.lens != null) {
            graphics.renderItem(new ItemStack(LensClient.lens.item()), cx - 8, cy - 8);
        }
        LensType hovered = LensClient.hover >= 0 && LensClient.hover < n ? LensClient.options.get(LensClient.hover) : LensClient.lens;
        if (hovered != null) {
            graphics.drawCenteredString(mc.font, Component.translatable(hovered.translationKey()), cx, cy + 56, 0xFFFFFF);
        }
    }
}
