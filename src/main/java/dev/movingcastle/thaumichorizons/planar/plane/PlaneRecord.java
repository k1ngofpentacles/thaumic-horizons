package dev.movingcastle.thaumichorizons.planar.plane;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

/**
 * One pocket plane (original {@code PocketPlaneData} plus the rift's position), saved in overworld {@link PlaneData}. Plane ids are 1-based; plane
 * N is centred at x 0, y 128, z {@code 256 (N - 1)} of the pocket dimension. Immutable; changes make a new record.
 *
 * @param effects   the potion effect ids of the original's {@code addEffects}, in its order and with its duplicates (stored only; H7-3 applies them)
 * @param returnDim dimension id of the rift that made the plane; {@code returnPos} its block
 * @param portals   the four gateway slots (A to D), {@link Portal#FREE} when unused (H7-4)
 */
public record PlaneRecord(int id, String name, int colour, int radius, long seed, PlaneProfile profile, List<String> effects, String returnDim,
        BlockPos returnPos, List<Portal> portals) {
    public static final int SLOTS = 4;

    /** A gateway slot: the dimension and block of the receptacle. */
    public record Portal(String dim, BlockPos pos) {
        public static final Portal FREE = new Portal("", BlockPos.ZERO);
        public static final Codec<Portal> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("dim").forGetter(Portal::dim), BlockPos.CODEC.fieldOf("pos").forGetter(Portal::pos)).apply(i, Portal::new));

        public boolean free() {
            return this.dim.isEmpty();
        }
    }

    public static final Codec<PlaneRecord> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("id").forGetter(PlaneRecord::id),
            Codec.STRING.fieldOf("name").forGetter(PlaneRecord::name),
            Codec.INT.fieldOf("colour").forGetter(PlaneRecord::colour),
            Codec.INT.fieldOf("radius").forGetter(PlaneRecord::radius),
            Codec.LONG.fieldOf("seed").forGetter(PlaneRecord::seed),
            PlaneProfile.CODEC.fieldOf("profile").forGetter(PlaneRecord::profile),
            Codec.STRING.listOf().fieldOf("effects").forGetter(PlaneRecord::effects),
            Codec.STRING.fieldOf("return_dim").forGetter(PlaneRecord::returnDim),
            BlockPos.CODEC.fieldOf("return_pos").forGetter(PlaneRecord::returnPos),
            Portal.CODEC.listOf().fieldOf("portals").forGetter(PlaneRecord::portals)).apply(i, PlaneRecord::new));

    public PlaneRecord {
        List<Portal> slots = new ArrayList<>(portals);
        while (slots.size() < SLOTS) {
            slots.add(Portal.FREE);
        }
        portals = List.copyOf(slots);
        effects = List.copyOf(effects);
    }

    /** Centre of the plane in the pocket dimension. */
    public BlockPos centre() {
        return new BlockPos(0, 128, zCentre(this.id));
    }

    public static int zCentre(int id) {
        return 256 * (id - 1);
    }

    /** The plane whose cell holds block z (cells are 256 wide, centred on {@link #zCentre}); at least 1. */
    public static int idAtZ(int z) {
        return Math.floorDiv(z + 128, 256) + 1;
    }

    /** The key of everything the generator reads (a change to the name or a portal slot must not rebuild the plan). */
    public GenKey genKey() {
        return new GenKey(this.id, this.seed, this.radius, this.profile);
    }

    public PlaneRecord withPortal(int slot, Portal portal) {
        List<Portal> p = new ArrayList<>(this.portals);
        p.set(slot, portal);
        return new PlaneRecord(this.id, this.name, this.colour, this.radius, this.seed, this.profile, this.effects, this.returnDim, this.returnPos, p);
    }

    public record GenKey(int id, long seed, int radius, PlaneProfile profile) {
    }
}
