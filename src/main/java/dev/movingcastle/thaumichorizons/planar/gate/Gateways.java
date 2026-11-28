package dev.movingcastle.thaumichorizons.planar.gate;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneData;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneRecord;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import dev.movingcastle.thaumichorizons.registry.THPlanarGate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Opening, closing and walking through the gateways (original {@code TileSlot.makePortal/destroyPortal}, {@code BlockPortalTH}, {@code PocketPlaneData.makePortal}). */
public final class Gateways {
    public enum Result { OPENED, NO_KEY, ALREADY_OPEN, BANNED, FULL, NO_FRAME, NO_VIS, NO_PLANE }

    private Gateways() {
    }

    @javax.annotation.Nullable
    private static ResourceKey<Level> dimKey(String dim) {
        ResourceLocation id = ResourceLocation.tryParse(dim);
        if (id == null) {
            org.slf4j.LoggerFactory.getLogger("thaumichorizons").warn("Gateway slot has a corrupt dimension '{}'; treating the portal as stale", dim);
            return null;
        }
        return ResourceKey.create(Registries.DIMENSION, id);
    }

    // ---------------------------------------------------------------- open
    /** Opens the gateway the receptacle at {@code pos} stands in. Nothing changes and nothing is paid unless the result is OPENED. */
    public static Result open(ServerLevel level, BlockPos pos, ReceptacleBlockEntity be, ItemStack wand, @Nullable Player payer) {
        if (be.key == null) {
            return Result.NO_KEY;
        }
        if (be.open) {
            return Result.ALREADY_OPEN;
        }
        if (GatewayRules.banned(level.dimension())) {
            return Result.BANNED;
        }
        MinecraftServer server = level.getServer();
        PlaneData data = PlaneData.get(server);
        PlaneRecord rec = data.get(be.key.planeId());
        ServerLevel pocket = server.getLevel(RiftBlockEntity.POCKET);
        if (rec == null || pocket == null) {
            return Result.NO_PLANE;
        }
        int slot = GatewayRules.firstFree(rec.portals());
        if (slot < 0) {
            return Result.FULL;
        }
        int alignment = GatewayFrame.alignment(level, pos);
        if (alignment == 0) {
            return Result.NO_FRAME;
        }
        if (!(wand.getItem() instanceof ItemWand) || !WandVisHelper.payCosts(wand, payer, GatewayRules.cost(), false, true)) {
            return Result.NO_VIS;
        }
        boolean x = alignment == 1;
        convert(level, pos, x);
        be.aligned = x;
        be.which = slot + 1;
        be.open = true;
        be.sync();
        PlaneRecord updated = rec.withPortal(slot, new PlaneRecord.Portal(level.dimension().location().toString(), pos));
        data.put(updated);
        buildPlaneSide(pocket, updated, be.which, true);
        WandVisHelper.payCosts(wand, payer, GatewayRules.cost(), true, true);
        level.playSound(null, pos, TTSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return Result.OPENED;
    }

    /** Every frame cell becomes a gateway block (numbered as the original) and every interior cell a portal pane. */
    public static void convert(ServerLevel level, BlockPos pos, boolean x) {
        Direction.Axis axis = GatewayFrame.axis(x);
        for (GatewayFrame.Cell c : GatewayFrame.FRAME) {
            level.setBlock(GatewayFrame.at(pos, x, c.dx(), c.dy()), THPlanarGate.GATEWAY.get().defaultBlockState()
                    .setValue(GatewayBlock.PART, c.part()).setValue(GatewayBlock.AXIS, axis), 3);
        }
        for (int[] i : GatewayFrame.INTERIOR) {
            level.setBlock(GatewayFrame.at(pos, x, i[0], i[1]), THPlanarGate.PORTAL.get().defaultBlockState().setValue(GatePortalBlock.AXIS, axis), 3);
        }
    }

    /** Frame blocks back to Advanced Alchemical Construct and Ancient Stone, the interior cleared. */
    public static void restore(ServerLevel level, BlockPos pos, boolean x) {
        for (GatewayFrame.Cell c : GatewayFrame.FRAME) {
            BlockPos p = GatewayFrame.at(pos, x, c.dx(), c.dy());
            if (level.getBlockState(p).getBlock() instanceof GatewayBlock) {
                level.setBlock(p, (c.corner() ? GatewayFrame.cornerBlock() : GatewayFrame.edgeBlock()).defaultBlockState(), 3);
            }
        }
        for (int[] i : GatewayFrame.INTERIOR) {
            BlockPos p = GatewayFrame.at(pos, x, i[0], i[1]);
            if (level.getBlockState(p).getBlock() instanceof GatePortalBlock) {
                level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /** True when slot {@code which} of the plane still points at an open receptacle (else it is stale and must be freed). */
    public static boolean slotLive(@Nullable ServerLevel target, PlaneRecord.Portal slot, int which) {
        return target != null && !slot.free() && target.getBlockEntity(slot.pos()) instanceof ReceptacleBlockEntity be && be.open && be.which == which;
    }

    // ---------------------------------------------------------------- close
    /** Closes an open gateway: frame blocks restored, interior cleared, the plane's slot freed and its boundary portal sealed. Safe to call twice. */
    public static void close(ServerLevel level, BlockPos pos, ReceptacleBlockEntity be) {
        if (!be.open) {
            return;
        }
        be.open = false;
        int which = be.which;
        be.which = 0;
        restore(level, pos, be.aligned);
        if (be.key != null && which >= 1) {
            MinecraftServer server = level.getServer();
            PlaneData data = PlaneData.get(server);
            PlaneRecord rec = data.get(be.key.planeId());
            ServerLevel pocket = server.getLevel(RiftBlockEntity.POCKET);
            if (rec != null && ownsSlot(rec, which, level, pos)) {
                PlaneRecord freed = rec.withPortal(which - 1, PlaneRecord.Portal.FREE);
                data.put(freed);
                if (pocket != null) {
                    buildPlaneSide(pocket, freed, which, false);
                }
            }
        }
        level.playSound(null, pos, TTSounds.CRAFTFAIL.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        be.sync();
    }

    /** True when the plane's slot {@code which} records this very receptacle. */
    public static boolean ownsSlot(PlaneRecord rec, int which, ServerLevel level, BlockPos pos) {
        PlaneRecord.Portal p = rec.portals().get(which - 1);
        return !p.free() && p.pos().equals(pos) && p.dim().equals(level.dimension().location().toString());
    }

    // ---------------------------------------------------------------- the plane's boundary portal
    /** Builds (open) or seals (closed) side {@code which} of the plane: a 3x3 of portal blocks with boundary behind, or boundary blocks. */
    public static void buildPlaneSide(ServerLevel pocket, PlaneRecord rec, int which, boolean open) {
        int zc = PlaneRecord.zCentre(rec.id());
        BlockState boundary = THPlanar.PLANAR_BOUNDARY.get().defaultBlockState();
        BlockState portal = THPlanarGate.PORTAL.get().defaultBlockState().setValue(GatePortalBlock.AXIS, GatewayRules.portalAxis(which));
        for (BlockPos p : GatewayRules.portalCells(which, rec.radius(), zc)) {
            pocket.setBlock(p, open ? portal : boundary, 2);
        }
        for (BlockPos p : GatewayRules.backCells(which, rec.radius(), zc)) {
            pocket.setBlock(p, boundary, 2);
        }
        if (open) {
            for (BlockPos p : GatewayRules.alcoveCells(which, rec.radius(), zc, GatewayRules.rings(rec))) {
                BlockState s = pocket.getBlockState(p);
                if (!s.isAir() && !s.is(THPlanar.PLANAR_BOUNDARY.get()) && s.getDestroySpeed(pocket, p) >= 0.0F) {
                    pocket.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    // ---------------------------------------------------------------- travel
    /** Called every tick a player's body is in a portal block. */
    public static void touch(ServerLevel level, BlockPos pos, ServerPlayer player) {
        if (player.isPassenger() || player.isVehicle()) {
            return;
        }
        if (player.getPortalCooldown() > 0) {
            player.setPortalCooldown(10);
            return;
        }
        player.setPortalCooldown(10);
        if (level.dimension().equals(RiftBlockEntity.POCKET)) {
            fromPlane(level, pos, player);
        } else {
            fromWorld(level, pos, player);
        }
        player.setPortalCooldown(10);
    }

    /** The receptacle a portal block belongs to, found by climbing the column to the frame; null when the frame is gone. */
    @Nullable
    public static BlockPos receptacleAbove(ServerLevel level, BlockPos portal) {
        BlockPos p = portal;
        while (level.getBlockState(p.above()).getBlock() instanceof GatePortalBlock) {
            p = p.above();
        }
        BlockPos top = p.above();
        BlockState s = level.getBlockState(top);
        if (s.getBlock() instanceof ReceptacleBlock) {
            return top;
        }
        if (s.getBlock() instanceof GatewayBlock) {
            return GatewayFrame.receptacleOf(top, s.getValue(GatewayBlock.PART), s.getValue(GatewayBlock.AXIS));
        }
        return null;
    }

    private static void fromWorld(ServerLevel level, BlockPos pos, ServerPlayer player) {
        BlockPos rp = receptacleAbove(level, pos);
        if (rp == null || !(level.getBlockEntity(rp) instanceof ReceptacleBlockEntity be) || !be.open || be.key == null) {
            level.removeBlock(pos, false);
            player.displayClientMessage(Component.translatable("message.thaumichorizons.gateway_gone"), true);
            return;
        }
        MinecraftServer server = level.getServer();
        PlaneRecord rec = PlaneData.get(server).get(be.key.planeId());
        ServerLevel pocket = server.getLevel(RiftBlockEntity.POCKET);
        if (rec == null || pocket == null) {
            player.displayClientMessage(Component.translatable("message.thaumichorizons.plane_missing"), true);
            return;
        }
        Vec3 target = GatewayRules.arrival(be.which, rec.radius(), PlaneRecord.zCentre(rec.id()));
        player.changeDimension(new DimensionTransition(pocket, target, Vec3.ZERO, GatewayRules.arrivalYaw(be.which), 0.0F, DimensionTransition.DO_NOTHING));
    }

    private static void fromPlane(ServerLevel pocket, BlockPos pos, ServerPlayer player) {
        MinecraftServer server = pocket.getServer();
        PlaneData data = PlaneData.get(server);
        int id = PlaneRecord.idAtZ(pos.getZ());
        PlaneRecord rec = data.get(id);
        if (rec == null) {
            return;
        }
        int which = GatewayRules.whichAt(pos, id);
        PlaneRecord.Portal slot = rec.portals().get(which - 1);
        ResourceKey<Level> targetKey = slot.free() ? null : dimKey(slot.dim());
        ServerLevel target = targetKey == null ? null : server.getLevel(targetKey);
        if (slotLive(target, slot, which) && target.getBlockEntity(slot.pos()) instanceof ReceptacleBlockEntity be) {
            Vec3 to = Vec3.atBottomCenterOf(slot.pos().below(2));
            player.changeDimension(new DimensionTransition(target, to, Vec3.ZERO, GatewayRules.exitYaw(be.aligned), 0.0F, DimensionTransition.DO_NOTHING));
            return;
        }
        // stale: the frame is gone (an explosion, /setblock) or the slot was never filled; free it and seal the portal
        PlaneRecord freed = slot.free() ? rec : rec.withPortal(which - 1, PlaneRecord.Portal.FREE);
        data.put(freed);
        Vec3 pad = dev.movingcastle.thaumichorizons.planar.plane.PlaneTransfer.arrival(freed);
        player.teleportTo(pocket, pad.x, pad.y, pad.z, player.getYRot(), player.getXRot());
        buildPlaneSide(pocket, freed, which, false);
        player.displayClientMessage(Component.translatable("message.thaumichorizons.gateway_gone"), true);
    }
}
