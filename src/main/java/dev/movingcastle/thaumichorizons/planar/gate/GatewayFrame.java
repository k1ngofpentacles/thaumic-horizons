package dev.movingcastle.thaumichorizons.planar.gate;

import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;

/**
 * The 5x5 gateway frame (original {@code TileSlot.checkBlocksX/Z}, {@code makePortal}). The receptacle is the top middle cell (0,0); the cell
 * (dx, dy) lies dx along the frame's axis and dy (0 to -4) below it. Four corners are Advanced Alchemical Constructs, eleven edge cells Ancient
 * Stone, the 3x3 interior (dx -1..1, dy -1..-3) must be air. Frame cells are numbered 0..14 in the original's iteration order (dx outer, dy inner).
 */
public final class GatewayFrame {
    /** One frame cell: its offset, whether it is a corner, and its part number 0..14 (the original's gateway block metadata). */
    public record Cell(int dx, int dy, boolean corner, int part) {
    }

    public static final List<Cell> FRAME;
    /** The nine interior offsets {dx, dy}. */
    public static final List<int[]> INTERIOR;

    static {
        List<Cell> frame = new ArrayList<>();
        List<int[]> inner = new ArrayList<>();
        int part = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy >= -4; dy--) {
                if (dx == 0 && dy == 0) {
                    continue;
                }
                if (Math.abs(dx) <= 1 && dy >= -3 && dy <= -1) {
                    inner.add(new int[] {dx, dy});
                } else {
                    frame.add(new Cell(dx, dy, Math.abs(dx) == 2 && (dy == 0 || dy == -4), part++));
                }
            }
        }
        FRAME = List.copyOf(frame);
        INTERIOR = List.copyOf(inner);
    }

    private GatewayFrame() {
    }

    public static Block cornerBlock() {
        return TTBlocks.ADVANCED_ALCHEMICAL_CONSTRUCT.get();
    }

    public static Block edgeBlock() {
        return TTBlocks.STONE_ANCIENT.get();
    }

    /** The world cell of offset (dx, dy) for a receptacle at {@code r}. */
    public static BlockPos at(BlockPos r, boolean xAligned, int dx, int dy) {
        return xAligned ? r.offset(dx, dy, 0) : r.offset(0, dy, dx);
    }

    public static Direction.Axis axis(boolean xAligned) {
        return xAligned ? Direction.Axis.X : Direction.Axis.Z;
    }

    public static Cell cellOfPart(int part) {
        return FRAME.get(part);
    }

    /** The receptacle that a gateway block of this part and axis belongs to. */
    public static BlockPos receptacleOf(BlockPos gateway, int part, Direction.Axis axis) {
        Cell c = cellOfPart(part);
        return axis == Direction.Axis.X ? gateway.offset(-c.dx(), -c.dy(), 0) : gateway.offset(0, -c.dy(), -c.dx());
    }

    /** True when every frame cell is the right block and the interior is air, for this alignment. */
    public static boolean intact(BlockGetter level, BlockPos r, boolean xAligned) {
        for (int[] i : INTERIOR) {
            if (!level.getBlockState(at(r, xAligned, i[0], i[1])).isAir()) {
                return false;
            }
        }
        for (Cell c : FRAME) {
            Block want = c.corner() ? cornerBlock() : edgeBlock();
            if (!level.getBlockState(at(r, xAligned, c.dx(), c.dy())).is(want)) {
                return false;
            }
        }
        return true;
    }

    /** 1 = X aligned (checked first, as the original), 2 = Z aligned, 0 = no frame. */
    public static int alignment(BlockGetter level, BlockPos r) {
        if (intact(level, r, true)) {
            return 1;
        }
        return intact(level, r, false) ? 2 : 0;
    }
}
