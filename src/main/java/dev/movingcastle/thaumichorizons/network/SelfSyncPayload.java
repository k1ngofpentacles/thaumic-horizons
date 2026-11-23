package dev.movingcastle.thaumichorizons.network;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import dev.movingcastle.thaumichorizons.self.SelfData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: a player's self-infusions and toggles (original {@code PacketPlayerInfusionSync}), on join, respawn and change. */
public record SelfSyncPayload(int entityId, SelfData data) implements CustomPacketPayload {
    public static final Type<SelfSyncPayload> TYPE = new Type<>(ThaumicHorizons.id("self_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelfSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SelfSyncPayload::entityId, SelfData.SYNC_CODEC, SelfSyncPayload::data, SelfSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelfSyncPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            Entity e = context.player().level().getEntity(payload.entityId());
            if (e instanceof Player player) {
                player.setData(THInfusion.SELF, payload.data());
            }
        });
    }
}
