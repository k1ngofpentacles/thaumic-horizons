package dev.movingcastle.thaumichorizons.planar.gate;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.eldritch.OuterLands;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneMath;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneRecord;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Pure rules of the gateways: the dimension ban, the four slots, the cost, and the plane-side portal geometry (original {@code PocketPlaneData.makePortal}). */
public final class GatewayRules {
    /** Feet height on arrival in a plane: the portal column is y 126..128 (the original stood at 128, with the head inside the shell). */
    public static final int ARRIVAL_Y = 126;
    public static final int PORTAL_Y0 = 126;
    public static final int PORTAL_Y1 = 128;
    /** 250 vis of each primal, in centivis. */
    public static final int COST_CENTIVIS = 25000;

    private GatewayRules() {
    }

    /** No gateway opens in the pocket dimension or the Outer Lands (the original's text promised it; its code never checked). */
    public static boolean banned(ResourceKey<Level> dimension) {
        return dimension.equals(RiftBlockEntity.POCKET) || dimension.equals(OuterLands.DIMENSION);
    }

    /** The first free slot 0..3 (A to D), or -1 when all four are in use. */
    public static int firstFree(List<PlaneRecord.Portal> portals) {
        for (int i = 0; i < portals.size() && i < PlaneRecord.SLOTS; i++) {
            if (portals.get(i).free()) {
                return i;
            }
        }
        return -1;
    }

    public static Map<ResourceKey<IAspect>, Integer> cost() {
        Map<ResourceKey<IAspect>, Integer> m = new LinkedHashMap<>();
        for (ResourceKey<IAspect> p : TTAspects.PRIMALS) {
            m.put(p, COST_CENTIVIS);
        }
        return m;
    }

    // ---------------------------------------------------------------- plane-side geometry (which 1..4 = A..D)
    /** Which side a portal block of plane {@code id} belongs to, from its position: 1 +z, 2 -z, 3 +x, 4 -x. */
    public static int whichAt(BlockPos pos, int planeId) {
        int dz = pos.getZ() - PlaneRecord.zCentre(planeId);
        int dx = pos.getX();
        if (Math.abs(dz) >= Math.abs(dx)) {
            return dz > 0 ? 1 : 2;
        }
        return dx > 0 ? 3 : 4;
    }

    /** The unit step from the plane's centre out to the shell on this side. */
    public static Direction outward(int which) {
        return switch (which) {
            case 1 -> Direction.SOUTH;
            case 2 -> Direction.NORTH;
            case 3 -> Direction.EAST;
            default -> Direction.WEST;
        };
    }

    /** The axis a portal block on this side spans (A and B face along z, so they span x). */
    public static Direction.Axis portalAxis(int which) {
        return which <= 2 ? Direction.Axis.X : Direction.Axis.Z;
    }

    private static BlockPos shellCentre(int which, int radius, int zc, int y) {
        Direction o = outward(which);
        return new BlockPos(o.getStepX() * radius, y, zc + o.getStepZ() * radius);
    }

    /** The 3x3 (y 126..128) of portal cells on the shell. */
    public static List<BlockPos> portalCells(int which, int radius, int zc) {
        List<BlockPos> out = new ArrayList<>();
        Direction side = outward(which).getClockWise();
        for (int l = -1; l <= 1; l++) {
            for (int y = PORTAL_Y0; y <= PORTAL_Y1; y++) {
                out.add(shellCentre(which, radius, zc, y).relative(side, l));
            }
        }
        return out;
    }

    /** The cells just behind the portal (outside the shell) that the original filled with boundary blocks. */
    public static List<BlockPos> backCells(int which, int radius, int zc) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : portalCells(which, radius, zc)) {
            out.add(p.relative(outward(which)));
        }
        return out;
    }

    /** Air cleared inward of the portal (through the ring layers and one block further) so an arriving player is not walled in; y 126..129. */
    public static List<BlockPos> alcoveCells(int which, int radius, int zc, int rings) {
        List<BlockPos> out = new ArrayList<>();
        Direction side = outward(which).getClockWise();
        Direction in = outward(which).getOpposite();
        for (int d = 1; d <= rings + 2; d++) {
            for (int l = -1; l <= 1; l++) {
                for (int y = PORTAL_Y0; y <= PORTAL_Y1 + 1; y++) {
                    out.add(shellCentre(which, radius, zc, y).relative(in, d).relative(side, l));
                }
            }
        }
        return out;
    }

    public static int rings(PlaneRecord rec) {
        return PlaneMath.rings(rec.profile()).size();
    }

    /** Where a player arrives in a plane through side {@code which}: the middle of the portal column (the original's positions, yaw facing inward). */
    public static Vec3 arrival(int which, int radius, int zc) {
        BlockPos c = shellCentre(which, radius, zc, ARRIVAL_Y);
        return new Vec3(c.getX() + 0.5, ARRIVAL_Y, c.getZ() + 0.5);
    }

    public static float arrivalYaw(int which) {
        return switch (which) {
            case 1 -> 180.0F;
            case 3 -> 90.0F;
            case 4 -> 270.0F;
            default -> 0.0F;
        };
    }

    /** The yaw a player faces on leaving a plane into the receptacle's gateway (original: 0 if X aligned else 270). */
    public static float exitYaw(boolean xAligned) {
        return xAligned ? 0.0F : 270.0F;
    }
}
