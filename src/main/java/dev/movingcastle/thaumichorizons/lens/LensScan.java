package dev.movingcastle.thaumichorizons.lens;

import com.leclowndu93150.thaumaturge.api.research.scan.ScanTarget;
import com.leclowndu93150.thaumaturge.api.research.scan.ScanningManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Server half of the Scholar's lens: validates a scan request and runs the Thaumaturge scan (original {@code PacketScannedToServer}). */
public final class LensScan {
    public static final int BLOCK = 0;
    public static final int ENTITY = 1;
    public static final double RANGE_SQR = 16.0 * 16.0;

    private LensScan() {
    }

    /** True when the player wears the Scholar's lens, the target is in reach and a scan ran. */
    public static boolean scan(ServerPlayer player, int kind, BlockPos pos, int entityId) {
        if (LensManager.current(player) != LensType.SCHOLAR) {
            return false;
        }
        ScanTarget target;
        if (kind == ENTITY) {
            Entity e = player.level().getEntity(entityId);
            if (e == null || e.isRemoved() || player.distanceToSqr(e) > RANGE_SQR) {
                return false;
            }
            target = ScanTarget.entity(e);
        } else {
            if (!player.level().isLoaded(pos) || player.distanceToSqr(Vec3.atCenterOf(pos)) > RANGE_SQR) {
                return false;
            }
            target = ScanTarget.block(pos);
        }
        ScanningManager.scan(player, target);
        return true;
    }
}
