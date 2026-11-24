package dev.movingcastle.thaumichorizons.planar.plane;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Every pocket plane, saved with the overworld (original {@code pocketplane.dat}). Planes are never deleted. The map is concurrent because the
 * chunk generator reads it on worker threads while the server thread adds planes.
 */
public final class PlaneData extends SavedData {
    public static final String NAME = "thaumichorizons_planes";
    private final Map<Integer, PlaneRecord> planes = new ConcurrentSkipListMap<>();

    /** The data of the running server, for the chunk generator (set on server start, cleared on stop). */
    @Nullable
    private static volatile PlaneData current;

    public static SavedData.Factory<PlaneData> factory() {
        return new SavedData.Factory<>(PlaneData::new, PlaneData::load, null);
    }

    public static PlaneData get(MinecraftServer server) {
        PlaneData data = server.overworld().getDataStorage().computeIfAbsent(factory(), NAME);
        current = data;
        return data;
    }

    @Nullable
    public static PlaneData current() {
        return current;
    }

    public static void clearCurrent() {
        current = null;
    }

    /** The record with this id, or null. */
    @Nullable
    public PlaneRecord get(int id) {
        return this.planes.get(id);
    }

    public List<PlaneRecord> all() {
        return new ArrayList<>(this.planes.values());
    }

    public int count() {
        return this.planes.size();
    }

    /** The next free id (1-based, no gaps: planes are never deleted). */
    public int nextId() {
        return this.planes.size() + 1;
    }

    public void put(PlaneRecord record) {
        this.planes.put(record.id(), record);
        this.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (PlaneRecord r : this.planes.values()) {
            PlaneRecord.CODEC.encodeStart(NbtOps.INSTANCE, r).result().ifPresent(list::add);
        }
        tag.put("planes", list);
        return tag;
    }

    public static PlaneData load(CompoundTag tag, HolderLookup.Provider registries) {
        PlaneData data = new PlaneData();
        for (Tag t : tag.getList("planes", Tag.TAG_COMPOUND)) {
            PlaneRecord.CODEC.parse(NbtOps.INSTANCE, t).result().ifPresent(r -> data.planes.put(r.id(), r));
        }
        return data;
    }
}
