package dev.movingcastle.thaumichorizons.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** All custom packets. */
public final class THNetwork {
    private static final String VERSION = "1";

    private THNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION);
        registrar.playToClient(SelfSyncPayload.TYPE, SelfSyncPayload.STREAM_CODEC, SelfSyncPayload::handle);
        registrar.playToClient(TenancySyncPayload.TYPE, TenancySyncPayload.STREAM_CODEC, TenancySyncPayload::handle);
        registrar.playToClient(PlaneNamesPayload.TYPE, PlaneNamesPayload.STREAM_CODEC, PlaneNamesPayload::handle);
        registrar.playToClient(CloudRainPayload.TYPE, CloudRainPayload.STREAM_CODEC, CloudRainPayload::handle);
        registrar.playToClient(CloudColumnsPayload.TYPE, CloudColumnsPayload.STREAM_CODEC, CloudColumnsPayload::handle);
        registrar.playToServer(SelfKeyPayload.TYPE, SelfKeyPayload.STREAM_CODEC, SelfKeyPayload::handle);
        registrar.playToServer(ChangeLensPayload.TYPE, ChangeLensPayload.STREAM_CODEC, ChangeLensPayload::handle);
        registrar.playToServer(ScholarScanPayload.TYPE, ScholarScanPayload.STREAM_CODEC, ScholarScanPayload::handle);
    }
}
