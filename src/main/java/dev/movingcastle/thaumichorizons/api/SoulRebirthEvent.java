package dev.movingcastle.thaumichorizons.api;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.Event;

/**
 * Posted on {@code NeoForge.EVENT_BUS} (server side) when a player is reborn at the vat by the Soul Beacon, after the new
 * self-infusions took hold. Not cancellable.
 */
public class SoulRebirthEvent extends Event {
    private final ServerPlayer player;
    private final boolean anyInfusion;

    public SoulRebirthEvent(ServerPlayer player, boolean anyInfusion) {
        this.player = player;
        this.anyInfusion = anyInfusion;
    }

    public ServerPlayer player() {
        return player;
    }

    /** Whether any infusion took hold in the new body. */
    public boolean anyInfusion() {
        return anyInfusion;
    }
}
