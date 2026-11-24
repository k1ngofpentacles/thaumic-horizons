package dev.movingcastle.thaumichorizons.planar;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * Void crafting (original {@code TileVortex.handleVoidCrafting}): item entities inside a stable rift's 3x3x3 box are offered to the
 * registered handlers; the first handler that claims a stack consumes it and may store output on the rift or spawn things.
 * H7-1 ships the dispatcher with an empty registry; the products (putty, wisps, crystal wand, voidling) register in H7-5 and the
 * pearl that makes a plane in H7-2.
 */
public final class VoidCraft {
    /** One void-craft recipe. */
    public interface Handler {
        /** True when this handler takes the stack (checked before {@link #handle}). */
        boolean claims(ItemStack stack);

        /** The entity form of {@link #claims(ItemStack)}; handlers that need the thrower override it. */
        default boolean claims(ItemEntity item) {
            return claims(item.getItem());
        }

        /** Consumes the item entity (or part of its stack) and produces the result on the rift. */
        void handle(ServerLevel level, RiftBlockEntity rift, ItemEntity item);
    }

    private static final List<Handler> HANDLERS = new CopyOnWriteArrayList<>();

    private VoidCraft() {
    }

    public static void register(Handler handler) {
        HANDLERS.add(handler);
    }

    /** For tests: takes a handler out again. */
    public static void unregister(Handler handler) {
        HANDLERS.remove(handler);
    }

    public static int handlerCount() {
        return HANDLERS.size();
    }

    /** The scan box: the rift's own block and its 26 neighbours. */
    public static AABB box(BlockPos pos) {
        return new AABB(pos).inflate(1.0);
    }

    /** One scan (the rift calls it every 10 ticks while stable). Returns how many item entities a handler claimed. */
    public static int dispatch(ServerLevel level, BlockPos pos, RiftBlockEntity rift) {
        if (HANDLERS.isEmpty()) {
            return 0;
        }
        int claimed = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box(pos))) {
            if (!item.isAlive() || item.getItem().isEmpty()) {
                continue;
            }
            for (Handler handler : HANDLERS) {
                if (handler.claims(item)) {
                    handler.handle(level, rift, item);
                    claimed++;
                    break;
                }
            }
        }
        return claimed;
    }
}
