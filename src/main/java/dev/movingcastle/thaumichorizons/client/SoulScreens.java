package dev.movingcastle.thaumichorizons.client;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.soul.InspiratronMenu;
import dev.movingcastle.thaumichorizons.soul.SoulSieveBlockEntity;
import dev.movingcastle.thaumichorizons.soul.SoulSieveMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** The Soul Sieve and Inspiratron screens (original {@code GuiSoulExtractor} / {@code GuiInspiratron}, same textures and coordinates). */
public final class SoulScreens {
    private SoulScreens() {
    }

    public static final class Sieve extends AbstractContainerScreen<SoulSieveMenu> {
        private static final ResourceLocation TEXTURE = ThaumicHorizons.id("textures/gui/soul_sieve.png");

        public Sieve(SoulSieveMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.imageWidth = 176;
            this.imageHeight = 166;
            this.inventoryLabelY = 10000;
            this.titleLabelY = 10000;
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            super.render(g, mouseX, mouseY, partial);
            this.renderTooltip(g, mouseX, mouseY);
        }

        @Override
        protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
            g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
            int left = this.menu.ticksLeft();
            if (left > 0) {
                int i = left * 39 / SoulSieveBlockEntity.MAX_TICKS;
                g.blit(TEXTURE, this.leftPos + 91, this.topPos + 58 - i, 176, 166 - i, 35, i, 256, 256);
            }
        }
    }

    public static final class Inspiratron extends AbstractContainerScreen<InspiratronMenu> {
        private static final ResourceLocation TEXTURE = ThaumicHorizons.id("textures/gui/inspiratron.png");

        public Inspiratron(InspiratronMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.imageWidth = 176;
            this.imageHeight = 219;
            this.inventoryLabelY = 10000;
            this.titleLabelY = 10000;
        }

        @Override
        public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            super.render(g, mouseX, mouseY, partial);
            this.renderTooltip(g, mouseX, mouseY);
        }

        @Override
        protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
            g.blit(TEXTURE, this.leftPos, this.topPos, 0, 0, this.imageWidth, this.imageHeight, 256, 256);
            int i = this.menu.progress() * 28 / 100;
            if (i > 0) {
                g.blit(TEXTURE, this.leftPos + 66, this.topPos + 102, 176, 158 - i, 44, i, 256, 256);
            }
        }
    }
}
