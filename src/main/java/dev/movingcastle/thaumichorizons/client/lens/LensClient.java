package dev.movingcastle.thaumichorizons.client.lens;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanKeys;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanTarget;
import com.leclowndu93150.thaumaturge.api.research.scan.ScannedBlock;
import com.leclowndu93150.thaumaturge.api.research.scan.ScannedEntity;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanningManager;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.client.effect.ClientEffects;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.leclowndu93150.thaumaturge.content.item.ThaumometerItem;
import com.leclowndu93150.thaumaturge.content.research.scan.ScanNode;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import com.mojang.blaze3d.platform.InputConstants;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.boat.GreatwoodBoat;
import dev.movingcastle.thaumichorizons.boat.ThaumiumBoat;
import dev.movingcastle.thaumichorizons.lens.LensManager;
import dev.movingcastle.thaumichorizons.lens.LensScan;
import dev.movingcastle.thaumichorizons.lens.LensType;
import dev.movingcastle.thaumichorizons.network.ChangeLensPayload;
import dev.movingcastle.thaumichorizons.network.ScholarScanPayload;
import dev.movingcastle.thaumichorizons.registry.THLens;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client side of the lenses: the V key and the lens wheel, the Scholar's lens count, the Kirlian entity list, the Evanescent swap, the
 * water and fire screen overlays, and the registrations. The worn lens is read once per tick ({@link #lens}); frames only read it.
 */
public final class LensClient {
    public static final KeyMapping CHANGE_LENS = new KeyMapping("key.thaumichorizons.change_lens", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B,
            "key.categories.thaumichorizons");
    /** Ticks the Scholar's lens takes to scan something new (the original counted about 250 frames, roughly four seconds). */
    public static final int SCAN_TICKS = 80;
    public static final int KIRLIAN_RANGE = 24;

    /** The lens worn right now (read each tick). */
    @Nullable
    public static LensType lens;
    public static boolean wheelOpen;
    /** Render harness only: keeps the wheel open without the key held. */
    public static boolean forced;
    public static List<LensType> options = new ArrayList<>();
    public static int hover = -1;

    /** Kirlian: the creatures to mark, refreshed every tick. */
    public static List<LivingEntity> kirlian = new ArrayList<>();

    // Scholar's lens
    @Nullable
    public static Object scanKey;
    public static int scanCount;
    @Nullable
    public static Component scanName;
    public static List<com.leclowndu93150.thaumaturge.api.aspect.AspectInstance> scanAspects = List.of();
    public static boolean scanKnown;

    private LensClient() {
    }

    @EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            event.register(CHANGE_LENS);
        }

        @SubscribeEvent
        public static void screens(RegisterMenuScreensEvent event) {
            event.register(THLens.CASE_MENU.get(), LensCaseScreen::new);
        }

        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.<GreatwoodBoat>registerEntityRenderer(THLens.GREATWOOD_BOAT.get(),
                    ctx -> new ArcaneBoatRenderer<>(ctx, net.minecraft.world.entity.vehicle.Boat.Type.SPRUCE, ArcaneBoatRenderer.GREATWOOD_TINT, null));
            event.<ThaumiumBoat>registerEntityRenderer(THLens.THAUMIUM_BOAT.get(),
                    ctx -> new ArcaneBoatRenderer<>(ctx, net.minecraft.world.entity.vehicle.Boat.Type.CHERRY, ArcaneBoatRenderer.THAUMIUM_TINT,
                            ThaumicHorizons.id("textures/entity/thaumium_boat_runes.png")));
        }

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(ThaumicHorizons.id("lens_hud"), new LensHud());
        }
    }

    @EventBusSubscriber(modid = ThaumicHorizons.MODID, value = Dist.CLIENT)
    public static final class GameEvents {
        private GameEvents() {
        }

        @SubscribeEvent
        public static void tick(ClientTickEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer player = mc.player;
            if (player == null || mc.level == null) {
                lens = null;
                closeWheel(mc, false);
                EvanescentPatch.restore();
                return;
            }
            LensManager.Found goggles = LensManager.findGoggles(player);
            lens = goggles == null ? null : LensManager.lensOf(goggles.stack());
            keys(mc, player, goggles != null);
            EvanescentPatch.tick(mc, lens == LensType.EVANESCENT);
            kirlianTick(mc, player);
            scholarTick(mc, player);
        }

        @SubscribeEvent
        public static void screenEffect(RenderBlockScreenEffectEvent event) {
            if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.WATER && lens == LensType.ECHO) {
                event.setCanceled(true);
            } else if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE && event.getPlayer().getVehicle() instanceof ThaumiumBoat) {
                event.setCanceled(true);
            }
        }

        @SubscribeEvent
        public static void tooltip(ItemTooltipEvent event) {
            ItemStack stack = event.getItemStack();
            LensType type = stack.has(THLens.LENS.get()) ? LensType.byId(stack.get(THLens.LENS.get())) : null;
            if (type != null) {
                event.getToolTip().add(1, Component.translatable("item.thaumichorizons.lens.worn", Component.translatable(type.translationKey()))
                        .withStyle(net.minecraft.ChatFormatting.AQUA));
            }
        }
    }

    // ---------------------------------------------------------------- key and wheel
    private static void keys(Minecraft mc, LocalPlayer player, boolean hasGoggles) {
        while (CHANGE_LENS.consumeClick()) {
            if (mc.screen != null || !hasGoggles) {
                continue;
            }
            if (player.isShiftKeyDown()) {
                PacketDistributor.sendToServer(new ChangeLensPayload(LensManager.REMOVE));
            } else {
                options = LensManager.available(player);
                if (!options.isEmpty()) {
                    wheelOpen = true;
                    hover = -1;
                    mc.mouseHandler.releaseMouse();
                }
            }
        }
        if (wheelOpen) {
            if (mc.screen != null) {
                closeWheel(mc, false);
            } else if (forced) {
                return;
            } else if (!CHANGE_LENS.isDown()) {
                closeWheel(mc, true);
            } else {
                hover = hoverIndex(mc);
            }
        }
    }

    private static int hoverIndex(Minecraft mc) {
        double scale = (double) mc.getWindow().getGuiScaledWidth() / mc.getWindow().getScreenWidth();
        double dx = mc.mouseHandler.xpos() * scale - mc.getWindow().getGuiScaledWidth() / 2.0;
        double dy = mc.mouseHandler.ypos() * scale - mc.getWindow().getGuiScaledHeight() / 2.0;
        if (options.isEmpty() || Math.hypot(dx, dy) < 12.0) {
            return -1;
        }
        double angle = Math.atan2(dx, -dy);
        if (angle < 0) {
            angle += Math.PI * 2;
        }
        double step = Math.PI * 2 / options.size();
        return (int) Math.round(angle / step) % options.size();
    }

    private static void closeWheel(Minecraft mc, boolean choose) {
        if (!wheelOpen) {
            return;
        }
        if (choose && hover >= 0 && hover < options.size() && options.get(hover) != lens) {
            PacketDistributor.sendToServer(new ChangeLensPayload(options.get(hover).id));
        }
        wheelOpen = false;
        hover = -1;
        if (mc.screen == null) {
            mc.mouseHandler.grabMouse();
        }
    }

    // ---------------------------------------------------------------- Kirlian
    private static void kirlianTick(Minecraft mc, LocalPlayer player) {
        kirlian.clear();
        if (lens != LensType.KIRLIAN || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        AABB box = player.getBoundingBox().inflate(KIRLIAN_RANGE);
        for (LivingEntity e : mc.level.getEntitiesOfClass(LivingEntity.class, box, x -> x != player && !(x instanceof ArmorStand) && !x.isSpectator())) {
            kirlian.add(e);
        }
    }

    public static boolean undead(LivingEntity e) {
        return e.getType().is(EntityTypeTags.UNDEAD);
    }

    // ---------------------------------------------------------------- Scholar
    private static void scholarTick(Minecraft mc, LocalPlayer player) {
        if (lens != LensType.SCHOLAR || mc.screen != null) {
            resetScan();
            return;
        }
        ScanTarget target = ThaumometerItem.resolveTarget(mc.level, player);
        Object key;
        Component name;
        AspectList aspects;
        ResourceLocation researchKey;
        if (target instanceof ScannedEntity se) {
            Entity e = se.entity();
            key = e.getId();
            name = e.getDisplayName();
            aspects = ScanningManager.aspectsOf(player, target);
            researchKey = ScanKeys.entity(e.getType());
        } else if (target instanceof ScannedBlock sb) {
            key = sb.pos().immutable();
            if (mc.level.getBlockEntity(sb.pos()) instanceof BlockEntityNode node) {
                name = Component.translatable("block.thaumaturge.node");
                aspects = node.getAspects();
                researchKey = ScanNode.researchKey(mc.level, sb.pos());
            } else {
                ItemStack stack = ScanningManager.stackOf(player, target);
                if (stack.isEmpty()) {
                    resetScan();
                    return;
                }
                name = stack.getHoverName();
                aspects = ScanningManager.aspectsOf(player, target);
                researchKey = ScanKeys.item(stack.getItem());
            }
        } else {
            resetScan();
            return;
        }
        if (!key.equals(scanKey)) {
            scanKey = key;
            scanCount = 0;
        }
        scanName = name;
        boolean fresh = ScanningManager.isStillScannable(player, target);
        scanKnown = !fresh && PlayerResearchAccess.of(player).knows(researchKey);
        scanAspects = scanKnown ? aspects.entries() : List.of();
        if (!fresh) {
            scanCount = 0;
            return;
        }
        scanCount++;
        if (scanCount % 6 == 0) {
            mc.level.playLocalSound(player.getX(), player.getY(), player.getZ(), TTSounds.CAMERA_TICKS.get(), SoundSource.PLAYERS, 0.2F,
                    0.45F + mc.level.random.nextFloat() * 0.1F, false);
        }
        if (scanCount % 2 == 0) {
            if (target instanceof ScannedEntity se) {
                Entity e = se.entity();
                ClientEffects.blockRunes(mc.level, e.getX() - 0.5, e.getY() + e.getEyeHeight() / 2, e.getZ() - 0.5, 0.3F + mc.level.random.nextFloat() * 0.7F,
                        0.0F, 0.3F + mc.level.random.nextFloat() * 0.7F, (int) (e.getBbHeight() * 15.0F), 0.03F);
            } else if (target instanceof ScannedBlock sb) {
                ClientEffects.blockRunes(mc.level, sb.pos().getX(), sb.pos().getY() + 0.25, sb.pos().getZ(), 0.3F + mc.level.random.nextFloat() * 0.7F,
                        0.0F, 0.3F + mc.level.random.nextFloat() * 0.7F, 15, 0.03F);
            }
        }
        if (scanCount >= SCAN_TICKS) {
            if (target instanceof ScannedEntity se) {
                PacketDistributor.sendToServer(new ScholarScanPayload(LensScan.ENTITY, net.minecraft.core.BlockPos.ZERO, se.entity().getId()));
            } else if (target instanceof ScannedBlock sb) {
                PacketDistributor.sendToServer(new ScholarScanPayload(LensScan.BLOCK, sb.pos(), 0));
            }
            scanCount = -20;
        }
    }

    private static void resetScan() {
        scanKey = null;
        scanCount = 0;
        scanName = null;
        scanAspects = List.of();
        scanKnown = false;
    }
}
