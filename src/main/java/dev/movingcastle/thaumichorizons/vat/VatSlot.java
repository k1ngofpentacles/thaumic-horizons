package dev.movingcastle.thaumichorizons.vat;

import net.minecraft.util.StringRepresentable;

/**
 * Where a vat part stands in the 3x3 footprint, as the compass side of the controller (north = -z, east = +x). Only the look
 * depends on it: every face texture of the original's per-position renderers is picked from the slot and the layer.
 */
public enum VatSlot implements StringRepresentable {
    CENTRE("c", 0, 0), N("n", 0, -1), NE("ne", 1, -1), E("e", 1, 0), SE("se", 1, 1), S("s", 0, 1), SW("sw", -1, 1), W("w", -1, 0),
    NW("nw", -1, -1);

    private final String name;
    public final int sx;
    public final int sz;

    VatSlot(String name, int sx, int sz) {
        this.name = name;
        this.sx = sx;
        this.sz = sz;
    }

    /** The slot at offset ({@code sx}, {@code sz}) from the vat's centre column, each -1, 0 or 1. */
    public static VatSlot of(int sx, int sz) {
        for (VatSlot s : values()) {
            if (s.sx == sx && s.sz == sz) {
                return s;
            }
        }
        return CENTRE;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
