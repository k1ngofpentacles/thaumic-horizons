package dev.movingcastle.thaumichorizons;

import dev.movingcastle.thaumichorizons.network.THNetwork;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THCreativeTabs;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import dev.movingcastle.thaumichorizons.registry.THEntities;
import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THMenus;
import dev.movingcastle.thaumichorizons.registry.THRecipes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Thaumic Horizons (Kentington, LGPL) ported to NeoForge 1.21.1 on top of Thaumaturge.
 * Skeleton only: the registries are wired and empty; content arrives phase by phase (H1-H7).
 */
@Mod(ThaumicHorizons.MODID)
public final class ThaumicHorizons {
    public static final String MODID = "thaumichorizons";
    public static final Logger LOG = LoggerFactory.getLogger("Thaumic Horizons");

    public ThaumicHorizons(IEventBus modBus, ModContainer container) {
        THDataComponents.COMPONENTS.register(modBus);
        THBlocks.BLOCKS.register(modBus);
        THBlocks.BLOCK_ENTITIES.register(modBus);
        THItems.ITEMS.register(modBus);
        THEntities.ENTITY_TYPES.register(modBus);
        THMenus.MENUS.register(modBus);
        THRecipes.SERIALIZERS.register(modBus);
        THRecipes.TYPES.register(modBus);
        THCreativeTabs.TABS.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THSpellBehaviors.BEHAVIORS.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THParticles.PARTICLES.register(modBus);
        dev.movingcastle.thaumichorizons.soul.SoulBinding.ATTACHMENTS.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THVat.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THInfusion.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THGolem.register(modBus, container);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, dev.movingcastle.thaumichorizons.self.SelfConfig.SPEC,
                "thaumichorizons-self.toml");
        dev.movingcastle.thaumichorizons.vat.VatBlockEntity.SELF_INFUSION_HOOKS.add(dev.movingcastle.thaumichorizons.self.SelfInfusions::rebirth);
        dev.movingcastle.thaumichorizons.registry.THSpecies.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THTools.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THMachines.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THLens.register(modBus);
        dev.movingcastle.thaumichorizons.registry.THPlanar.register(modBus);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, dev.movingcastle.thaumichorizons.planar.plane.PlaneConfig.SPEC,
                "thaumichorizons-plane.toml");
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, dev.movingcastle.thaumichorizons.planar.RiftConfig.SPEC,
                "thaumichorizons-server.toml");
        THCorpusFallback.register(modBus);
        modBus.addListener(THNetwork::register);
        modBus.addListener(dev.movingcastle.thaumichorizons.block.SeroconverterBlockEntity::registerCapabilities);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
