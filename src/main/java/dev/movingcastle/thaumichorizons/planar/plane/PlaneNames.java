package dev.movingcastle.thaumichorizons.planar.plane;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.movingcastle.thaumichorizons.network.PlaneNamesPayload;

/** Client-side copy of the plane names and colours (synced by {@link PlaneNamesPayload}), plus the server-side senders. */
public final class PlaneNames {
    /** One plane as the client needs it (keystone tooltips and tints in H7-4, the plane's own name on arrival). */
    public record Entry(int id, String name, int colour) {
    }

    private static final Map<Integer, Entry> CLIENT = new ConcurrentHashMap<>();

    private PlaneNames() {
    }

    public static void replace(List<Entry> entries) {
        CLIENT.clear();
        for (Entry e : entries) {
            CLIENT.put(e.id(), e);
        }
    }

    @Nullable
    public static Entry get(int id) {
        return CLIENT.get(id);
    }

    public static void clearClient() {
        CLIENT.clear();
    }

    private static PlaneNamesPayload payload(PlaneData data) {
        List<Entry> list = new ArrayList<>();
        for (PlaneRecord r : data.all()) {
            list.add(new Entry(r.id(), r.name(), r.colour()));
        }
        return new PlaneNamesPayload(list);
    }

    public static void send(ServerPlayer player) {
        PlaneData data = PlaneData.get(player.server);
        PacketDistributor.sendToPlayer(player, payload(data));
    }

    public static void sendAll(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(payload(PlaneData.get(server)));
    }
}
