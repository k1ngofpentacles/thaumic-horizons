package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.nodes.NodeType;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Hungry host nodes held at NORMAL by Vortex Attenuator beams. Several attenuators may beam one node: the node's real type is
 * remembered once and restored when the last beam goes (beam stopped, attenuator removed or unloaded). The host may re-type a held
 * node meanwhile (a Fading node drifts to Tainted); the restore only touches a node that is still NORMAL.
 * Server only, in memory: an attenuator saves the original type itself and re-acquires on load.
 */
public final class NodeHolds {
    private record Hold(NodeType original, Set<BlockPos> holders) {
    }

    private static final Map<GlobalPos, Hold> HOLDS = new HashMap<>();

    private NodeHolds() {
    }

    /** True while an attenuator holds the node at the position. */
    public static boolean isHeld(ServerLevel level, BlockPos node) {
        return HOLDS.containsKey(GlobalPos.of(level.dimension(), node));
    }

    /** The type a held node will get back, or null when it is not held. */
    @Nullable
    public static NodeType originalOf(ServerLevel level, BlockPos node) {
        Hold h = HOLDS.get(GlobalPos.of(level.dimension(), node));
        return h == null ? null : h.original();
    }

    /**
     * An attenuator at {@code holder} starts holding the node. The first holder records the node's type ({@code savedOriginal} when
     * the attenuator reloaded with a type it had saved, else the node's current type) and sets it NORMAL. Returns the original type.
     */
    public static NodeType acquire(ServerLevel level, BlockPos nodePos, BlockPos holder, BlockEntityNode node, @Nullable NodeType savedOriginal) {
        GlobalPos key = GlobalPos.of(level.dimension(), nodePos);
        Hold hold = HOLDS.get(key);
        if (hold == null) {
            hold = new Hold(savedOriginal != null ? savedOriginal : node.getNodeType(), new HashSet<>());
            HOLDS.put(key, hold);
        }
        hold.holders().add(holder);
        if (node.getNodeType() != NodeType.NORMAL) {
            node.setNodeType(NodeType.NORMAL);
        }
        return hold.original();
    }

    /** The attenuator at {@code holder} stops holding; the last holder to go restores the node. */
    public static void release(ServerLevel level, BlockPos nodePos, BlockPos holder) {
        GlobalPos key = GlobalPos.of(level.dimension(), nodePos);
        Hold hold = HOLDS.get(key);
        if (hold == null) {
            return;
        }
        hold.holders().remove(holder);
        if (!hold.holders().isEmpty()) {
            return;
        }
        HOLDS.remove(key);
        if (level.isLoaded(nodePos) && level.getBlockEntity(nodePos) instanceof BlockEntityNode node && node.getNodeType() == NodeType.NORMAL) {
            node.setNodeType(hold.original());
        }
    }

    public static void clear() {
        HOLDS.clear();
    }

    /** For tests: how many nodes are held. */
    public static int size() {
        return HOLDS.size();
    }
}
