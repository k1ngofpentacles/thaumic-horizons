package dev.movingcastle.thaumichorizons.mixin.client;

import com.leclowndu93150.thaumaturge.api.research.IResearchCategory;
import com.leclowndu93150.thaumaturge.client.screen.research.ThaumonomiconBrowserScreen;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.movingcastle.thaumichorizons.client.ResearchBackdrop;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes the quilted, repeated Thaumic Horizons tab background in the Thaumonomicon: the host samples past the texture edge
 * with GL wrap, and our texture is not seamless. This draws our tab's background as one clamped copy, panned by the clamped
 * map position (math in {@link ResearchBackdrop}). It ports the idea of TC4 GuiResearchBrowser.genResearchBackground (original
 * code, nothing copied). Four sibling mods carry the same shape, each gated on its own namespace.
 * Host watch item: ThaumonomiconBrowserScreen.renderBackgroundLayers and blitLegacyBackground.
 */
@Mixin(value = ThaumonomiconBrowserScreen.class, remap = false)
public abstract class HorizonsResearchBackgroundMixin {
    private static final int VIRTUAL = 4096;

    @Shadow private Holder.Reference<IResearchCategory> activeCategory;
    @Shadow private float screenZoom;
    @Shadow private int guiBoundsLeft;
    @Shadow private int guiBoundsTop;
    @Shadow private int guiBoundsRight;
    @Shadow private int guiBoundsBottom;

    private static boolean th$active;
    private static int th$locX;
    private static int th$locY;
    private static float th$zoom;
    private static int th$left;
    private static int th$top;
    private static int th$right;
    private static int th$bottom;

    @Inject(method = "renderBackgroundLayers", at = @At("HEAD"), require = 0)
    private void th$begin(GuiGraphics graphics, int locX, int locY, CallbackInfo ci) {
        th$active = activeCategory != null
                && "thaumichorizons".equals(activeCategory.value().background().getNamespace());
        if (th$active) {
            th$locX = locX;
            th$locY = locY;
            th$zoom = screenZoom;
            th$left = guiBoundsLeft;
            th$top = guiBoundsTop;
            th$right = guiBoundsRight;
            th$bottom = guiBoundsBottom;
        }
    }

    @Inject(method = "blitLegacyBackground", at = @At("HEAD"), cancellable = true, require = 0)
    private static void th$blit(GuiGraphics graphics, ResourceLocation texture, int x, int y, int w, int h,
                                float offsetU, float offsetV, int size, CallbackInfo ci) {
        if (!"thaumichorizons".equals(texture.getNamespace()) || !th$active) {
            return;
        }
        float fw = ResearchBackdrop.window(w, w, h);
        float fh = ResearchBackdrop.window(h, w, h);
        float tx = ResearchBackdrop.pan(th$locX, th$left, th$right, th$zoom);
        float ty = ResearchBackdrop.pan(th$locY, th$top, th$bottom, th$zoom);
        int uW = Math.round(fw * VIRTUAL);
        int vH = Math.round(fh * VIRTUAL);
        // t * (S - uW), not start(t, fw) * S: with uW rounded, this keeps u + uW <= S exactly (no sliver of wrap).
        float u = tx * (VIRTUAL - uW);
        float v = ty * (VIRTUAL - vH);
        RenderSystem.enableBlend();
        graphics.blit(texture, x, y, w, h, u, v, uW, vH, VIRTUAL, VIRTUAL);
        ci.cancel();
    }
}
