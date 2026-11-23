package dev.movingcastle.thaumichorizons.network;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.lens.LensScan;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Client to server: the Scholar's lens finished counting on a target (a block, or an entity id). The server checks the lens and the reach. */
public record ScholarScanPayload(int kind, BlockPos pos, int entityId) implements CustomPacketPayload {
    public static final Type<ScholarScanPayload> TYPE = new Type<>(ThaumicHorizons.id("scholar_scan"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScholarScanPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScholarScanPayload::kind, BlockPos.STREAM_CODEC, ScholarScanPayload::pos,
            ByteBufCodecs.VAR_INT, ScholarScanPayload::entityId, ScholarScanPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ScholarScanPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                LensScan.scan(player, payload.kind(), payload.pos(), payload.entityId());
            }
        });
    }
}
