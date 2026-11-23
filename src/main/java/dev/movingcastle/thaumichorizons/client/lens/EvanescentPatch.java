package dev.movingcastle.thaumichorizons.client.lens;

import dev.movingcastle.thaumichorizons.lens.EvanescentBlock;
import dev.movingcastle.thaumichorizons.registry.THLens;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The Evanescent lens' see-through (original {@code RenderEventHandler.setBlocksEvanescent}): the 3 x 3 cells of the plane of the face
 * you look at, centred on the targeted block, are swapped in the CLIENT world for {@code evanescent}, which draws clear and lets light
 * through. Decision H5: the swap happens when the target changes (not every frame) and is undone when it changes again or the lens goes.
 * Cells with block entities or light, and anything that is not a full cube, stay as they are (the original text: complex objects stay
 * opaque). Flags 18 = update clients (re-render) without neighbour updates or shape updates.
 */
public final class EvanescentPatch {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    @Nullable
    private static ClientLevel level;
    private static final List<BlockPos> CELLS = new ArrayList<>();
    @Nullable
    private static BlockPos key;
    @Nullable
    private static Direction keyFace;

    private EvanescentPatch() {
    }

    public static boolean active() {
        return !CELLS.isEmpty();
    }

    public static int cellCount() {
        return CELLS.size();
    }

    /** Called every client tick. */
    public static void tick(Minecraft mc, boolean lensWorn) {
        if (level != null && level != mc.level) {
            forget();
        }
        HitResult hit = mc.hitResult;
        if (!lensWorn || mc.level == null || !(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK) {
            restore();
            return;
        }
        if (block.getBlockPos().equals(key) && block.getDirection() == keyFace && !CELLS.isEmpty()) {
            return;
        }
        restore();
        patch(mc.level, block);
    }

    public static boolean canReveal(ClientLevel world, BlockPos pos, BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && !state.hasBlockEntity() && state.getLightEmission() == 0
                && !state.is(THLens.EVANESCENT.get()) && state.isCollisionShapeFullBlock(world, pos);
    }

    private static void patch(ClientLevel world, BlockHitResult hit) {
        Direction face = hit.getDirection();
        BlockPos centre = hit.getBlockPos();
        Direction u;
        Direction v;
        switch (face.getAxis()) {
            case X -> {
                u = Direction.UP;
                v = Direction.SOUTH;
            }
            case Y -> {
                u = Direction.EAST;
                v = Direction.SOUTH;
            }
            default -> {
                u = Direction.UP;
                v = Direction.EAST;
            }
        }
        level = world;
        key = centre;
        keyFace = face;
        BlockState ev = THLens.EVANESCENT.get().defaultBlockState();
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                BlockPos p = centre.relative(u, i).relative(v, j);
                BlockState state = world.getBlockState(p);
                if (canReveal(world, p, state)) {
                    EvanescentBlock.REAL.put(p.asLong(), state);
                    CELLS.add(p);
                    world.setBlock(p, ev, FLAGS);
                }
            }
        }
    }

    /** Puts the real blocks back (a cell the server has changed meanwhile, or that was mined, is left as it is). */
    public static void restore() {
        if (CELLS.isEmpty()) {
            key = null;
            keyFace = null;
            return;
        }
        ClientLevel world = level;
        for (BlockPos p : CELLS) {
            BlockState real = EvanescentBlock.REAL.remove(p.asLong());
            if (world != null && real != null && world.getBlockState(p).is(THLens.EVANESCENT.get())) {
                world.setBlock(p, real, FLAGS);
            }
        }
        forget();
    }

    private static void forget() {
        for (BlockPos p : CELLS) {
            EvanescentBlock.REAL.remove(p.asLong());
        }
        CELLS.clear();
        level = null;
        key = null;
        keyFace = null;
    }
}
