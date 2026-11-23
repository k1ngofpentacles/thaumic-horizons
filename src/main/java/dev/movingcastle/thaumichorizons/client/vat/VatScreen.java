package dev.movingcastle.thaumichorizons.client.vat;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.vat.VatMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * The vat's GUI (original {@code GuiVat}): 176x209 texture, a lock over the reagent slots without the incarnation research,
 * the occupant's hearts in half-heart steps at (56+7i, 12), nine to a row. The infusion icon strip (texture y 209) is
 * drawn when creature infusion arrives.
 */
public final class VatScreen extends AbstractContainerScreen<VatMenu> {
    private static final ResourceLocation TEXTURE = ThaumicHorizons.id("textures/gui/guivat.png");

    public VatScreen(VatMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 209;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (!menu.hasIncarnation()) {
            g.blit(TEXTURE, leftPos + 58, topPos + 30, 176, 163, 57, 20);
        }
        float max = menu.maxHealth() / 2.0F;
        if (menu.health() >= 0.0F && max > 0.0F) {
            float hearts = menu.health() / 2.0F;
            for (int i = 0; i < (int) max; i++) {
                int x = leftPos + 56 + 7 * (i % 9);
                int y = topPos + 12 + 7 * (i / 9);
                if (hearts >= i + 1) {
                    g.blit(TEXTURE, x, y, 176, 126, 7, 6);
                } else {
                    g.blit(TEXTURE, x, y, 176, 120, 7, 6);
                    if (hearts >= i + 0.5F) {
                        g.blit(TEXTURE, x, y, 176, 126, 4, 6);
                    }
                }
            }
        }
        // infusion icons: up to 12, four to a row, from the strip at y 209 (original: (55+16*(k%4), 56+17*(k/4)))
        // a standing-by effigy shows its self-infusions from the strip at y 225 (u = 16 * (id - 1)), flagged by SELF_STRIP
        int slot = 0;
        boolean self = (menu.traitMask() & dev.movingcastle.thaumichorizons.vat.VatBlockEntity.SELF_STRIP) != 0;
        for (int i = 0; i < (self ? 12 : 10); i++) {
            if ((menu.traitMask() & (1 << i)) != 0) {
                g.blit(TEXTURE, leftPos + 55 + 16 * (slot % 4), topPos + 56 + 17 * (slot / 4), 16 * i, self ? 225 : 209, 16, 16);
                slot++;
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
    }
}
