package dev.movingcastle.thaumichorizons.client;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.client.AspectRendering;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.machine.EssentiaDynamoBlockEntity;
import dev.movingcastle.thaumichorizons.machine.EtherealShardBlockEntity;
import dev.movingcastle.thaumichorizons.machine.NodeMonitorBlock;
import dev.movingcastle.thaumichorizons.machine.NodeMonitorBlockEntity;
import dev.movingcastle.thaumichorizons.machine.PrimalOutput;
import dev.movingcastle.thaumichorizons.machine.VisDynamoBlockEntity;
import dev.movingcastle.thaumichorizons.machine.VisDynamoMenu;
import dev.movingcastle.thaumichorizons.registry.THMachines;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client side of the H6 vis machines: own models (boxes, own textures), the Vis Dynamo's toggle screen. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MachineClient {
    private static final ResourceLocation BASE_TEX = SoulModels.tex("dynamo_base");
    private static final ResourceLocation ESSENTIA_BASE_TEX = SoulModels.tex("essentia_dynamo_base");
    private static final ResourceLocation GOLD_RING_TEX = SoulModels.tex("gold_ring");
    private static final ResourceLocation THAUMIUM_RING_TEX = SoulModels.tex("thaumium_ring");
    private static final ResourceLocation MONITOR_TEX = SoulModels.tex("node_monitor");
    private static final ResourceLocation SCREEN_TEX = SoulModels.tex("node_monitor_screen");
    private static final ResourceLocation SCREEN_ACTIVE_TEX = SoulModels.tex("node_monitor_screen_active");
    private static final ResourceLocation SHARD_TEX = SoulModels.tex("ethereal_shard");
    private static ModelPart base;
    private static ModelPart ring;
    private static ModelPart monitorPlate;
    private static ModelPart monitorScreen;
    private static ModelPart shardCore;
    private static ModelPart shardMote;

    private MachineClient() {
    }

    private static synchronized void init() {
        if (base != null) {
            return;
        }
        SoulModels.Box slab = new SoulModels.Box(0, 0, -8, 20, -8, 16, 4, 16);
        SoulModels.Box column = new SoulModels.Box(0, 20, -3, 14, -3, 6, 6, 6);
        base = SoulModels.build(64, 32, slab, column);
        ring = SoulModels.build(64, 32, new SoulModels.Box(0, 0, -5, -1, -5, 10, 2, 2), new SoulModels.Box(0, 4, -5, -1, 3, 10, 2, 2),
                new SoulModels.Box(0, 8, -5, -1, -3, 2, 2, 6), new SoulModels.Box(0, 12, 3, -1, -3, 2, 2, 6));
        monitorPlate = SoulModels.build(64, 32, new SoulModels.Box(0, 0, -8, 20, -8, 16, 4, 16));
        monitorScreen = SoulModels.build(64, 32, new SoulModels.Box(0, 0, -5, 19, -5, 10, 1, 10));
        shardCore = SoulModels.build(32, 32, new SoulModels.Box(0, 0, -2, -6, -2, 4, 12, 4), new SoulModels.Box(16, 0, -3, -2, -3, 6, 4, 6));
        shardMote = SoulModels.build(32, 32, new SoulModels.Box(0, 16, -1, -1, -1, 2, 2, 2));
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(THMachines.VIS_DYNAMO_BE.get(), ctx -> new DynamoRenderer<VisDynamoBlockEntity>(ctx, false));
        event.registerBlockEntityRenderer(THMachines.ESSENTIA_DYNAMO_BE.get(), ctx -> new DynamoRenderer<EssentiaDynamoBlockEntity>(ctx, true));
        event.registerBlockEntityRenderer(THMachines.NODE_MONITOR_BE.get(), MonitorRenderer::new);
        event.registerBlockEntityRenderer(THMachines.ETHEREAL_SHARD_BE.get(), ShardRenderer::new);
    }

    @SubscribeEvent
    public static void screens(RegisterMenuScreensEvent event) {
        event.register(THMachines.VIS_DYNAMO_MENU.get(), DynamoScreen::new);
    }

    /** Both dynamos: a base and a ring (the larger one tilting, a smaller inner one counter-spinning) that rises while the dynamo runs. */
    private static final class DynamoRenderer<T extends net.minecraft.world.level.block.entity.BlockEntity> implements BlockEntityRenderer<T> {
        private final boolean essentia;

        DynamoRenderer(BlockEntityRendererProvider.Context context, boolean essentia) {
            this.essentia = essentia;
        }

        @Override
        public void render(T be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            init();
            float rise;
            float rot;
            float rot2;
            if (be instanceof VisDynamoBlockEntity v) {
                rise = v.rise;
                rot = v.rotation + partial * (v.isActive() ? 6.0F : 2.0F);
                rot2 = v.rotation2 + partial * (v.isActive() ? 4.0F : 1.0F);
            } else {
                EssentiaDynamoBlockEntity e = (EssentiaDynamoBlockEntity) be;
                rise = e.rise;
                rot = e.rotation + partial * (e.ticksProvided() > 0 ? 6.0F : 2.0F);
                rot2 = e.rotation2 + partial * (e.ticksProvided() > 0 ? 4.0F : 1.0F);
            }
            pose.pushPose();
            SoulModels.begin(pose);
            SoulModels.draw(base, pose, buffers, RenderType.entityCutoutNoCull(this.essentia ? ESSENTIA_BASE_TEX : BASE_TEX), light);
            pose.popPose();
            ResourceLocation ringTex = this.essentia ? THAUMIUM_RING_TEX : GOLD_RING_TEX;
            RenderType type = RenderType.entityCutoutNoCull(ringTex);
            pose.pushPose();
            pose.translate(0.5, 0.78 + rise, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(rot));
            pose.mulPose(Axis.XP.rotationDegrees(rot2));
            SoulModels.draw(ring, pose, buffers, type, light);
            pose.mulPose(Axis.XP.rotationDegrees(-2.0F * rot2));
            pose.scale(0.5F, 0.5F, 0.5F);
            SoulModels.draw(ring, pose, buffers, type, light);
            pose.popPose();
        }
    }

    /** The monitor: a plate against the node's block (model built for the node below, turned to the real face) and a screen that flips when active. */
    private static final class MonitorRenderer implements BlockEntityRenderer<NodeMonitorBlockEntity> {
        MonitorRenderer(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(NodeMonitorBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            init();
            Direction face = be.getBlockState().getValue(NodeMonitorBlock.FACING);
            boolean on = be.getBlockState().getValue(NodeMonitorBlock.POWERED);
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            switch (face) {
                case UP -> pose.mulPose(Axis.XP.rotationDegrees(180.0F));
                case NORTH -> pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                case SOUTH -> pose.mulPose(Axis.XP.rotationDegrees(-90.0F));
                case EAST -> pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
                case WEST -> pose.mulPose(Axis.ZP.rotationDegrees(-90.0F));
                default -> {
                }
            }
            pose.translate(-0.5, -0.5, -0.5);
            SoulModels.begin(pose);
            SoulModels.draw(monitorPlate, pose, buffers, RenderType.entityCutoutNoCull(MONITOR_TEX), light);
            long time = be.getLevel() == null ? 0L : be.getLevel().getGameTime();
            boolean flip = on && (time / 15L) % 2L == 0L;
            ResourceLocation screen = on && !flip ? SCREEN_ACTIVE_TEX : SCREEN_TEX;
            SoulModels.draw(monitorScreen, pose, buffers, RenderType.entityCutoutNoCull(screen), on ? 0xF000F0 : light);
            pose.popPose();
        }
    }

    /** The Ethereal Shard: a spinning crystal with orbiting motes, glowing at full brightness. */
    private static final class ShardRenderer implements BlockEntityRenderer<EtherealShardBlockEntity> {
        ShardRenderer(BlockEntityRendererProvider.Context context) {
        }

        @Override
        public void render(EtherealShardBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            init();
            float t = (be.getLevel() == null ? 0L : be.getLevel().getGameTime()) + partial;
            RenderType type = RenderType.entityCutoutNoCull(SHARD_TEX);
            int bright = 0xF000F0;
            float bob = Mth.sin(t / 14.0F) * 0.03F;
            pose.pushPose();
            pose.translate(0.5, 0.5 + bob, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(t * 2.0F));
            SoulModels.draw(shardCore, pose, buffers, type, bright);
            pose.mulPose(Axis.YP.rotationDegrees(45.0F));
            SoulModels.draw(shardCore, pose, buffers, type, bright);
            pose.popPose();
            if (!be.getAspectsBase().isEmpty()) {
                for (int i = 0; i < 3; i++) {
                    float a = t * 0.08F + i * Mth.TWO_PI / 3.0F;
                    pose.pushPose();
                    pose.translate(0.5 + Mth.cos(a) * 0.3, 0.5 + Mth.sin(a * 1.7F) * 0.12, 0.5 + Mth.sin(a) * 0.3);
                    SoulModels.draw(shardMote, pose, buffers, type, bright);
                    pose.popPose();
                }
            }
        }
    }

    /** Original {@code GuiVisDynamo}: 111 x 104 panel, six primal tags at the original cells, a click flips one (greyed when off). */
    private static final class DynamoScreen extends AbstractContainerScreen<VisDynamoMenu> {
        private static final ResourceLocation TEXTURE = ThaumicHorizons.id("textures/gui/vis_dynamo.png");
        /** Tag cells in {@link PrimalOutput#ORDER} order: Aer, Terra, Ignis, Aqua, Ordo, Perditio. */
        private static final int[][] CELLS = {{11, 12}, {83, 11}, {11, 45}, {83, 45}, {11, 78}, {83, 78}};

        DynamoScreen(VisDynamoMenu menu, Inventory inventory, Component title) {
            super(menu, inventory, title);
            this.imageWidth = 111;
            this.imageHeight = 104;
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
            if (this.minecraft == null || this.minecraft.level == null) {
                return;
            }
            for (int i = 0; i < 6; i++) {
                Holder<IAspect> aspect = Aspects.resolve(this.minecraft.level, PrimalOutput.ORDER.get(i));
                int x = this.leftPos + CELLS[i][0];
                int y = this.topPos + CELLS[i][1];
                if (aspect != null) {
                    AspectRendering.renderGui(g, this.font, x, y, aspect, 0.0F);
                }
                if (!this.menu.enabled(i)) {
                    g.fill(x, y, x + 16, y + 16, 0xB0000000);
                }
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            double x = mouseX - this.leftPos;
            double y = mouseY - this.topPos;
            for (int i = 0; i < 6; i++) {
                if (x >= CELLS[i][0] && y >= CELLS[i][1] && x <= CELLS[i][0] + 16 && y <= CELLS[i][1] + 16) {
                    ScreenSounds.hhoff(this.minecraft);
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, i + 1);
                    }
                    return true;
                }
            }
            return super.mouseClicked(mouseX, mouseY, button);
        }
    }
}
