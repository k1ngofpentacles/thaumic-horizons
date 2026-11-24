package dev.movingcastle.thaumichorizons.network;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudControllers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: whether the overworld rains, for the planar clouds' rain (original {@code PacketRainState}, sent per cloud every 100 ticks; here once per
 * overworld rain change, on joining and on changing dimension). The client keeps it as a level attachment.
 */
public record CloudRainPayload(boolean raining) implements CustomPacketPayload {
    public static final Type<CloudRainPayload> TYPE = new Type<>(ThaumicHorizons.id("cloud_rain"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CloudRainPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CloudRainPayload::raining, CloudRainPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CloudRainPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> context.player().level().setData(CloudControllers.RAIN.get(), payload.raining()));
    }
}
