package dev.movingcastle.thaumichorizons.client;

import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.client.AspectRendering;
import com.leclowndu93150.thaumaturge.api.research.pool.AspectPoolAccess;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.block.SeroconverterBlockEntity;
import dev.movingcastle.thaumichorizons.blood.SyringeAffinity;
import dev.movingcastle.thaumichorizons.menu.SeroconverterMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Inventory;

/**
 * The Seroconverter's screen (original {@code GuiBloodInfuser}, same texture and coordinates): the eight selected essentia
 * (greyed until drawn), a sixteen-aspect palette of the aspects the player has discovered with scroll buttons, the single and
 * automatic mode switches, and two drawers on the right: the top one previews the effects the selection would give, the bottom
 * one shows the affinities of the aspect under the mouse. The click flash of the original is not ported.
 */
public final class SeroconverterScreen extends AbstractContainerScreen<SeroconverterMenu> {
    private static final ResourceLocation TEXTURE = ThaumicHorizons.id("textures/gui/seroconverter.png");
    private static final int PALETTE = 16;
    private int offset;
    private int topOut = 2;
    private int bottomOut = 2;
    private int hovered = -1;
    private List<SyringeAffinity.Result> preview = List.of();
    private String previewKey = "";

    public SeroconverterScreen(SeroconverterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 219;
        this.inventoryLabelY = 10000;
        this.titleLabelY = 10000;
    }

    // ---------------------------------------------------------------- helpers
    @Nullable
    private Holder<IAspect> aspect(int index) {
        List<ResourceLocation> aspects = SyringeAffinity.aspects();
        if (index < 0 || index >= aspects.size() || Minecraft.getInstance().level == null) {
            return null;
        }
        return Aspects.resolve(Minecraft.getInstance().level, ResourceKey.create(IAspect.REGISTRY_KEY, aspects.get(index)));
    }

    /** Aspect indices the player has discovered, in table order (original: the player's sorted known-aspect list). */
    private List<Integer> palette() {
        List<Integer> out = new ArrayList<>();
        var player = Minecraft.getInstance().player;
        for (int i = 0; i < SyringeAffinity.aspects().size(); i++) {
            Holder<IAspect> a = this.aspect(i);
            if (a != null && player != null && SyringeAffinity.hasEffects(i) && AspectPoolAccess.isDiscovered(player, a)) {
                out.add(i);
            }
        }
        return out;
    }

    private List<Integer> selection() {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < this.menu.selectedCount(); i++) {
            out.add(this.menu.selectedAt(i));
        }
        return out;
    }

    private void button(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx <= x + w && my <= y + h;
    }

    // ---------------------------------------------------------------- tick and render
    @Override
    protected void containerTick() {
        super.containerTick();
        List<Integer> selection = this.selection();
        String key = selection.toString();
        if (!key.equals(this.previewKey)) {
            this.previewKey = key;
            this.preview = SyringeAffinity.compute(selection);
        }
        this.topOut = this.preview.isEmpty() ? Math.max(2, this.topOut - 2) : Math.min(38, this.topOut + 2);
        this.bottomOut = this.hovered < 0 ? Math.max(2, this.bottomOut - 2) : Math.min(38, this.bottomOut + 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
        int x = mouseX - this.leftPos;
        int y = mouseY - this.topPos;
        List<Integer> palette = this.palette();
        for (int i = 0; i < PALETTE && this.offset + i < palette.size(); i++) {
            if (in(x, y, 14 + 18 * (i / 2), 83 + (i % 2 == 0 ? 18 : 0), 16, 16)) {
                Holder<IAspect> a = this.aspect(palette.get(this.offset + i));
                if (a != null) {
                    graphics.renderTooltip(this.font, AspectComponents.name(a), mouseX, mouseY);
                }
            }
        }
        if (in(x, y, 38, 57, 6, 6)) {
            graphics.renderTooltip(this.font, Component.translatable(ThaumicHorizons.MODID + ".seroconverter.single"), mouseX, mouseY);
        } else if (in(x, y, 38, 70, 6, 6)) {
            graphics.renderTooltip(this.font, Component.translatable(ThaumicHorizons.MODID + ".seroconverter.auto"), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
        int x = mouseX - this.leftPos;
        int y = mouseY - this.topPos;
        List<Integer> palette = this.palette();
        int max = Math.max(0, palette.size() - PALETTE);
        this.offset = Math.max(0, Math.min(this.offset, max + (max % 2)));

        // scroll buttons and mode markers
        graphics.blit(TEXTURE, this.leftPos + 111, this.topPos + 75, 177, this.offset > 0 ? 136 : 144, 24, 8);
        graphics.blit(TEXTURE, this.leftPos + 135, this.topPos + 75, 201, this.offset + PALETTE < palette.size() ? 136 : 144, 24, 8);
        if (this.menu.mode() == 1) {
            graphics.blit(TEXTURE, this.leftPos + 38, this.topPos + 57, 178, 130, 6, 6);
        } else if (this.menu.mode() == 2) {
            graphics.blit(TEXTURE, this.leftPos + 38, this.topPos + 70, 178, 130, 6, 6);
        }

        // selected essentia: 4 rows x 2 columns, dark until drawn
        for (int i = 0; i < this.menu.selectedCount(); i++) {
            int tx = this.leftPos + 54 + (i % 2) * 17;
            int ty = this.topPos + 12 + 17 * (i / 2);
            Holder<IAspect> a = this.aspect(this.menu.selectedAt(i));
            if (a == null) {
                AspectRendering.renderMissingGui(graphics, tx, ty);
            } else {
                AspectRendering.renderGui(graphics, this.font, tx, ty, a, 0.0F);
                if (!this.menu.drawnAt(i)) {
                    graphics.fill(tx, ty, tx + 16, ty + 16, 0x99000000);
                }
            }
        }

        // palette: 8 columns x 2 rows
        this.hovered = -1;
        for (int i = 0; i < PALETTE && this.offset + i < palette.size(); i++) {
            int px = 14 + 18 * (i / 2);
            int py = 83 + (i % 2 == 0 ? 18 : 0);
            Holder<IAspect> a = this.aspect(palette.get(this.offset + i));
            if (a != null) {
                AspectRendering.renderGui(graphics, this.font, this.leftPos + px, this.topPos + py, a, 0.0F);
            }
            if (in(x, y, px, py, 16, 16)) {
                this.hovered = palette.get(this.offset + i);
            }
        }

        // bottom drawer: affinities of the aspect under the mouse
        graphics.blit(TEXTURE, this.leftPos + 171, this.topPos + 69, 215 - this.bottomOut, 194, this.bottomOut, 59);
        if (this.hovered >= 0 && this.bottomOut == 38) {
            int n = 0;
            for (Map.Entry<ResourceLocation, Integer> e : SyringeAffinity.weights(this.hovered).entrySet()) {
                this.effectIcon(graphics, e.getKey(), 171 + (n % 2) * 18, 72 + (n / 2) * 18, String.valueOf(e.getValue()));
                n++;
            }
        }
        // top drawer: what the selection would give
        graphics.blit(TEXTURE, this.leftPos + 171, this.topPos + 25, 215 - this.topOut, 152, this.topOut, 41);
        if (!this.preview.isEmpty() && this.topOut == 38) {
            int n = 0;
            for (SyringeAffinity.Result r : this.preview) {
                this.effectIcon(graphics, r.effect(), 171 + (n % 2) * 18, 28 + (n / 2) * 18, String.valueOf(r.amplifier() + 1));
                n++;
            }
        }
    }

    private void effectIcon(GuiGraphics graphics, ResourceLocation effect, int x, int y, String label) {
        Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.getHolder(effect).orElse(null);
        if (holder == null) {
            return;
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getMobEffectTextures().get(holder);
        graphics.blit(this.leftPos + x, this.topPos + y, 0, 18, 18, sprite);
        graphics.drawString(this.font, label, this.leftPos + x, this.topPos + y, 0xFF808080, false);
    }

    // ---------------------------------------------------------------- input
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - this.leftPos;
        double y = mouseY - this.topPos;
        List<Integer> palette = this.palette();
        if (in(x, y, 38, 57, 6, 6)) {
            this.button(this.menu.mode() == 1 ? 0 : 1);
            return true;
        }
        if (in(x, y, 38, 70, 6, 6)) {
            this.button(this.menu.mode() == 2 ? 0 : 2);
            return true;
        }
        if (this.offset > 0 && in(x, y, 111, 75, 24, 8)) {
            this.offset -= 2;
            return true;
        }
        if (this.offset + PALETTE < palette.size() && in(x, y, 135, 75, 24, 8)) {
            this.offset += 2;
            return true;
        }
        for (int i = 0; i < PALETTE && this.offset + i < palette.size(); i++) {
            if (in(x, y, 14 + 18 * (i / 2), 83 + (i % 2 == 0 ? 18 : 0), 16, 16) && this.menu.selectedCount() < SeroconverterBlockEntity.MAX_SELECTED) {
                ScreenSounds.hhoff(this.minecraft);
                this.button(SeroconverterMenu.BUTTON_ADD + palette.get(this.offset + i));
                return true;
            }
        }
        for (int i = 0; i < this.menu.selectedCount(); i++) {
            if (in(x, y, 54 + (i % 2) * 17, 12 + 17 * (i / 2), 16, 16)) {
                ScreenSounds.hhoff(this.minecraft);
                this.button(SeroconverterMenu.BUTTON_REMOVE + i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
