package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import dev.movingcastle.thaumichorizons.registry.THMachines;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Polls the node it is fixed to every {@link #INTERVAL} ticks (the result only changes on node ticks) and sets {@code POWERED} while any
 * aspect of the node's base is at most 1 in stock. Works on any {@link BlockEntityNode} (jar nodes, energized nodes and the Ethereal Shard).
 */
public final class NodeMonitorBlockEntity extends BlockEntity {
    public static final int INTERVAL = 10;

    public NodeMonitorBlockEntity(BlockPos pos, BlockState state) {
        super(THMachines.NODE_MONITOR_BE.get(), pos, state);
    }

    /** True when some aspect the node can hold is down to a single point or empty. */
    public static boolean critical(BlockEntityNode node) {
        for (AspectInstance base : node.getAspectsBase().entries()) {
            if (base.amount() > 0 && node.getAspects().amountOf(base.aspect()) <= 1) {
                return true;
            }
        }
        return false;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, NodeMonitorBlockEntity be) {
        if ((level.getGameTime() + pos.hashCode()) % INTERVAL == 0) {
            poll(level, pos, state);
        }
    }

    /** One look at the node (the ticker's every {@link #INTERVAL} ticks; also called by tests). */
    public static void poll(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos.relative(state.getValue(NodeMonitorBlock.FACING))) instanceof BlockEntityNode node)) {
            return;
        }
        boolean on = critical(node);
        if (on != state.getValue(NodeMonitorBlock.POWERED)) {
            level.setBlock(pos, state.setValue(NodeMonitorBlock.POWERED, on), Block.UPDATE_ALL);
            level.updateNeighborsAt(pos, state.getBlock());
            level.updateNeighborsAt(pos.relative(state.getValue(NodeMonitorBlock.FACING)), state.getBlock());
        }
    }
}
