package dev.movingcastle.thaumichorizons.client;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.gate.KeystoneItem;
import dev.movingcastle.thaumichorizons.planar.gate.PlaneKey;
import dev.movingcastle.thaumichorizons.planar.gate.ReceptacleBlockEntity;
import dev.movingcastle.thaumichorizons.registry.THPlanarGate;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Tints: the keystone item by its plane colour (white when blank), the receptacle's keystone cube by the colour its block entity carries. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GateClient {
    private GateClient() {
    }

    @SubscribeEvent
    public static void itemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> {
            PlaneKey key = KeystoneItem.keyOf(stack);
            return key == null ? 0xFFFFFFFF : key.argb();
        }, THPlanarGate.KEYSTONE.get());
    }

    @SubscribeEvent
    public static void blockColours(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            if (level != null && pos != null && tint == 0 && level.getBlockEntity(pos) instanceof ReceptacleBlockEntity be && be.key != null) {
                return be.key.argb();
            }
            return 0xFFFFFFFF;
        }, THPlanarGate.KEYSTONE_RECEPTACLE.get());
    }
}
