package dev.movingcastle.thaumichorizons.network;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.self.SelfInfusions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client to server: a self-infusion key was pressed (original {@code PacketFingersToServer}, {@code PacketToggleClimbToServer},
 * {@code PacketToggleInvisibleToServer} in one; {@code action} is {@link SelfInfusions#KEY_FINGERS} and its siblings). The server
 * checks the sender holds the infusion itself.
 */
public record SelfKeyPayload(int action) implements CustomPacketPayload {
    public static final Type<SelfKeyPayload> TYPE = new Type<>(ThaumicHorizons.id("self_key"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelfKeyPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, SelfKeyPayload::action, SelfKeyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelfKeyPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SelfInfusions.handleKey(player, payload.action());
            }
        });
    }
}
