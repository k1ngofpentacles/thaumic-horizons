package dev.movingcastle.thaumichorizons.network;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudControllers;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: the rain columns of one chunk's clouds while it rains, one packed int each ({@code CloudRules.pack}: local x, z, y, kind, blocks down).
 * Sent when the chunk is watched and whenever a column changes, so the client never traces a ray (original: each client cloud traced its own).
 */
public record CloudColumnsPayload(int chunkX, int chunkZ, List<Integer> columns) implements CustomPacketPayload {
    public static final Type<CloudColumnsPayload> TYPE = new Type<>(ThaumicHorizons.id("cloud_columns"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CloudColumnsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CloudColumnsPayload::chunkX, ByteBufCodecs.VAR_INT, CloudColumnsPayload::chunkZ,
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), CloudColumnsPayload::columns, CloudColumnsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CloudColumnsPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            var map = context.player().level().getData(CloudControllers.COLUMNS.get());
            long key = ChunkPos.asLong(payload.chunkX(), payload.chunkZ());
            if (payload.columns().isEmpty()) {
                map.remove(key);
            } else {
                map.put(key, payload.columns().stream().mapToInt(Integer::intValue).toArray());
            }
        });
    }
}
