package dev.movingcastle.thaumichorizons.client.lens;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.lens.LensCaseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The Lens Case (original {@code GuiCase}, 176 x 233): six by three lens slots over the inventory. The panel art is drawn for this port. */
public final class LensCaseScreen extends AbstractContainerScreen<LensCaseMenu> {
    private static final ResourceLocation TEXTURE = ThaumicHorizons.id("textures/gui/lens_case.png");

    public LensCaseScreen(LensCaseMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 233;
        this.titleLabelX = 37;
        this.titleLabelY = 36;
        this.inventoryLabelY = 10000;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight);
    }
}
