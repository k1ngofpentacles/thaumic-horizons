package dev.movingcastle.thaumichorizons.planar.plane;

import dev.movingcastle.thaumichorizons.planar.RiftBlock;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Walking through a rift (original {@code TileVortex} step 7 and {@code VortexTeleporter}): a player whose body touches the rift block of a plane
 * goes to that plane's arrival pad, and a player touching the plane's exit vortex goes back. The exit is permanent: if the rift that made the
 * plane is gone (or its dimension is), the player goes to their respawn point instead of being stranded.
 */
public final class PlaneTransfer {
    /** Ticks of portal cooldown after a transfer (the original's 200). */
    public static final int COOLDOWN = 200;

    private PlaneTransfer() {
    }

    // ---------------------------------------------------------------- pure targets
    /** Where a player lands in a plane: on the pad beside the exit vortex (the original put them in the vortex and relied on its cooldown). */
    public static Vec3 arrival(PlaneRecord rec) {
        BlockPos c = PlanePlan.of(rec).exitPos();
        return new Vec3(c.getX() + 1.5, c.getY(), c.getZ() + 0.5);
    }

    /** The exit target: back to the origin rift when it still stands, else the player's respawn point. */
    public record Exit(boolean respawn, @Nullable ResourceKey<Level> dim, @Nullable Vec3 pos) {
    }

    public static Exit exitTarget(PlaneRecord rec, boolean originStands) {
        if (!originStands) {
            return new Exit(true, null, null);
        }
        ResourceKey<Level> key = returnKey(rec);
        if (key == null) {
            return new Exit(true, null, null);
        }
        return new Exit(false, key, Vec3.atBottomCenterOf(rec.returnPos()));
    }

    /** The saved return dimension, or null (one WARN) when the saved string is corrupt: callers take the respawn path. */
    @Nullable
    public static ResourceKey<Level> returnKey(PlaneRecord rec) {
        ResourceLocation id = ResourceLocation.tryParse(rec.returnDim());
        if (id == null) {
            org.slf4j.LoggerFactory.getLogger("thaumichorizons").warn("Plane {} has a corrupt return dimension '{}'; sending the player to their respawn point", rec.id(), rec.returnDim());
            return null;
        }
        return ResourceKey.create(Registries.DIMENSION, id);
    }

    // ---------------------------------------------------------------- the touch
    /**
     * Called by a rift every tick when it is the exit vortex of a plane ({@code pocket}) or a rift that made one ({@code planeId} &gt; 0): moves
     * every player touching the block. A player on cooldown only has the cooldown topped up to 10 (so standing in the rift never repeats a trip).
     */
    public static void touch(ServerLevel level, BlockPos pos, boolean pocket, int planeId) {
        if (level.players().isEmpty()) {
            return;
        }
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos))) {
            switch (choose(p.isPassenger() || p.isVehicle() || p.isSpectator(), p.getPortalCooldown(), pocket)) {
                case COOLDOWN -> p.setPortalCooldown(10);
                case LEAVE -> leave(p, PlaneRecord.idAtZ(pos.getZ()));
                case ENTER -> enter(p, planeId);
                case NONE -> {
                }
            }
        }
    }

    /** What a rift does with a player touching it. */
    public enum Action {
        NONE, COOLDOWN, ENTER, LEAVE
    }

    /** The pure choice {@link #touch} makes per player: skipped, cooldown topped up, or moved (out of a plane when {@code pocket}, else into it). */
    public static Action choose(boolean skipped, int portalCooldown, boolean pocket) {
        if (skipped) {
            return Action.NONE;
        }
        if (portalCooldown > 0) {
            return Action.COOLDOWN;
        }
        return pocket ? Action.LEAVE : Action.ENTER;
    }

    /** Sends a player into a plane (to its arrival pad); makes sure the exit vortex stands. */
    public static boolean enter(ServerPlayer player, int planeId) {
        MinecraftServer server = player.server;
        ServerLevel pocket = server.getLevel(RiftBlockEntity.POCKET);
        PlaneRecord rec = PlaneData.get(server).get(planeId);
        if (pocket == null || rec == null) {
            player.displayClientMessage(Component.translatable("message.thaumichorizons.plane_missing"), true);
            player.setPortalCooldown(COOLDOWN);
            return false;
        }
        ensureExit(pocket, rec);
        player.changeDimension(new DimensionTransition(pocket, arrival(rec), Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING));
        player.setPortalCooldown(COOLDOWN);
        return true;
    }

    /** Sends a player out of a plane (back to the rift that made it, or to their respawn point). */
    public static boolean leave(ServerPlayer player, int planeId) {
        MinecraftServer server = player.server;
        PlaneRecord rec = PlaneData.get(server).get(planeId);
        DimensionTransition transition = null;
        if (rec != null) {
            ResourceKey<Level> key = returnKey(rec);
            ServerLevel origin = key == null ? null : server.getLevel(key);
            boolean stands = origin != null && origin.getBlockState(rec.returnPos()).getBlock() instanceof RiftBlock;
            Exit exit = exitTarget(rec, stands);
            if (!exit.respawn()) {
                transition = new DimensionTransition(origin, exit.pos(), Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING);
            }
        }
        if (transition == null) {
            player.displayClientMessage(Component.translatable("message.thaumichorizons.plane_origin_gone"), true);
            transition = player.findRespawnPositionAndUseSpawnBlock(true, DimensionTransition.DO_NOTHING);
        }
        player.changeDimension(transition);
        player.setPortalCooldown(COOLDOWN);
        return true;
    }

    /** Puts the plane's exit vortex back if it is missing (the pad's centre, one above the floor). */
    public static void ensureExit(ServerLevel pocket, PlaneRecord rec) {
        BlockPos exit = PlanePlan.of(rec).exitPos();
        if (!(pocket.getBlockState(exit).getBlock() instanceof RiftBlock)) {
            pocket.setBlock(exit, THPlanar.PLANAR_VORTEX_CREATIVE.get().defaultBlockState(), 3);
        }
    }
}
