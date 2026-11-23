package dev.movingcastle.thaumichorizons.network;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.lens.LensManager;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: swap the worn lens (a lens id, or {@code remove}); original {@code PacketLensChangeToServer}. */
public record ChangeLensPayload(String name) implements CustomPacketPayload {
    public static final Type<ChangeLensPayload> TYPE = new Type<>(ThaumicHorizons.id("change_lens"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChangeLensPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.STRING_UTF8, ChangeLensPayload::name, ChangeLensPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ChangeLensPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                LensManager.change(player, payload.name());
            }
        });
    }
}
