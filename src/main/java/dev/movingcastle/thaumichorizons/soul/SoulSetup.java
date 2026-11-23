package dev.movingcastle.thaumichorizons.soul;

import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.entity.LostSoul;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THEntities;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

/** Mod-bus wiring for the soul content: hopper access, the Soulforge's essentia input, the Lost Soul's attributes. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class SoulSetup {
    private SoulSetup() {
    }

    @SubscribeEvent
    public static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, THBlocks.SOUL_SIEVE_BLOCK_ENTITY.get(), (be, side) -> new SidedInvWrapper(be, side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, THBlocks.INSPIRATRON_BLOCK_ENTITY.get(), (be, side) -> new SidedInvWrapper(be, side));
        EssentiaCapabilities.registerConduit(event, THBlocks.SOULFORGE_BLOCK_ENTITY.get(),
                (be, side) -> side != null && !be.connectsOn(side) ? null : be);
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(THEntities.LOST_SOUL.get(), LostSoul.attributes().build());
    }
}
