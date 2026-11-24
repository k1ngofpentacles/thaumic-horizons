package dev.movingcastle.thaumichorizons.network;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneNames;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: the names and colours of every pocket plane (the original read static server lists on the client, so a remote player saw
 * white and no names). Sent on login and whenever a plane is made; the client keeps them in {@link PlaneNames}.
 */
public record PlaneNamesPayload(List<PlaneNames.Entry> entries) implements CustomPacketPayload {
    public static final Type<PlaneNamesPayload> TYPE = new Type<>(ThaumicHorizons.id("plane_names"));
    private static final StreamCodec<RegistryFriendlyByteBuf, PlaneNames.Entry> ENTRY = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlaneNames.Entry::id, ByteBufCodecs.STRING_UTF8, PlaneNames.Entry::name, ByteBufCodecs.INT, PlaneNames.Entry::colour,
            PlaneNames.Entry::new);
    public static final StreamCodec<RegistryFriendlyByteBuf, PlaneNamesPayload> STREAM_CODEC = StreamCodec.composite(
            ENTRY.apply(ByteBufCodecs.list()), PlaneNamesPayload::entries, PlaneNamesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PlaneNamesPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> PlaneNames.replace(payload.entries()));
    }
}
