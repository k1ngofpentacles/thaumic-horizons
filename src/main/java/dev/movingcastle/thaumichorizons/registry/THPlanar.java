package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.NodeHolds;
import dev.movingcastle.thaumichorizons.planar.RiftBlock;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.TransductionAmplifierBlock;
import dev.movingcastle.thaumichorizons.planar.TransductionAmplifierBlockEntity;
import dev.movingcastle.thaumichorizons.planar.VortexAttenuatorBlock;
import dev.movingcastle.thaumichorizons.planar.VortexAttenuatorBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * H7-1 (the planar rift core): the Planar Conduit, the Transduction Amplifier, the Planar Vortex (and its creative variant), the
 * Vortex Attenuator and the vortex hum. Own registers, wired by one line in {@link ThaumicHorizons}.
 */
public final class THPlanar {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ThaumicHorizons.MODID);

    /** Wisp essence of one aspect (component {@link THDataComponents#WISP_ASPECT}); dropped by wisps, tag {@code c:wisp_essences}. */
    public static final DeferredItem<Item> WISP_ESSENCE = ITEMS.register("wisp_essence",
            () -> new dev.movingcastle.thaumichorizons.item.WispEssenceItem(new Item.Properties()));

    /** Plain item; the centre of the amplifier, attenuator, keystone and receptacle recipes. */
    public static final DeferredItem<Item> PLANAR_CONDUIT = ITEMS.register("planar_conduit", () -> new Item(new Item.Properties()));

    public static final DeferredBlock<TransductionAmplifierBlock> TRANSDUCTION_AMPLIFIER = BLOCKS.register("transduction_amplifier",
            () -> new TransductionAmplifierBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2.0F, 6.0F).sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<RiftBlock> PLANAR_VORTEX = BLOCKS.register("planar_vortex", () -> new RiftBlock(riftProperties(), false));
    public static final DeferredBlock<RiftBlock> PLANAR_VORTEX_CREATIVE = BLOCKS.register("planar_vortex_creative", () -> new RiftBlock(riftProperties(), true));
    public static final DeferredBlock<VortexAttenuatorBlock> VORTEX_ATTENUATOR = BLOCKS.register("vortex_attenuator",
            () -> new VortexAttenuatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(10.0F, 30.0F).sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> TRANSDUCTION_AMPLIFIER_ITEM = ITEMS.registerSimpleBlockItem("transduction_amplifier", TRANSDUCTION_AMPLIFIER,
            new Item.Properties());
    public static final DeferredItem<BlockItem> PLANAR_VORTEX_ITEM = ITEMS.registerSimpleBlockItem("planar_vortex", PLANAR_VORTEX, new Item.Properties());
    public static final DeferredItem<BlockItem> PLANAR_VORTEX_CREATIVE_ITEM = ITEMS.registerSimpleBlockItem("planar_vortex_creative", PLANAR_VORTEX_CREATIVE,
            new Item.Properties());
    public static final DeferredItem<BlockItem> VORTEX_ATTENUATOR_ITEM = ITEMS.registerSimpleBlockItem("vortex_attenuator", VORTEX_ATTENUATOR,
            new Item.Properties());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TransductionAmplifierBlockEntity>> AMPLIFIER_BE = BLOCK_ENTITIES.register(
            "transduction_amplifier", () -> BlockEntityType.Builder.of(TransductionAmplifierBlockEntity::new, TRANSDUCTION_AMPLIFIER.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RiftBlockEntity>> RIFT_BE = BLOCK_ENTITIES.register("planar_vortex",
            () -> BlockEntityType.Builder.of(RiftBlockEntity::new, PLANAR_VORTEX.get(), PLANAR_VORTEX_CREATIVE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VortexAttenuatorBlockEntity>> ATTENUATOR_BE = BLOCK_ENTITIES.register(
            "vortex_attenuator", () -> BlockEntityType.Builder.of(VortexAttenuatorBlockEntity::new, VORTEX_ATTENUATOR.get()).build(null));

    /** The rift's hum (about three seconds, replayed every 60 ticks). */
    public static final DeferredHolder<SoundEvent, SoundEvent> VORTEX_HUM = SOUNDS.register("planar_vortex_hum",
            () -> SoundEvent.createVariableRangeEvent(ThaumicHorizons.id("planar_vortex_hum")));

    private THPlanar() {
    }

    private static BlockBehaviour.Properties riftProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 20000.0F).sound(SoundType.WOOL).lightLevel(s -> 15)
                .noCollission().noOcclusion().noLootTable().isViewBlocking((s, l, p) -> false);
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(THPlanar::tab);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> NodeHolds.clear());
        NeoForge.EVENT_BUS.addListener(dev.movingcastle.thaumichorizons.planar.WispDrops::onDrops);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(PLANAR_CONDUIT.get());
            event.accept(TRANSDUCTION_AMPLIFIER_ITEM.get());
            event.accept(VORTEX_ATTENUATOR_ITEM.get());
            event.accept(PLANAR_VORTEX_ITEM.get());
            event.accept(PLANAR_VORTEX_CREATIVE_ITEM.get());
            // one wisp essence per aspect, as the essentia crystal is listed
            event.getParameters().holders().lookup(com.leclowndu93150.thaumaturge.api.aspect.IAspect.REGISTRY_KEY).ifPresent(aspects ->
                    aspects.listElements().forEach(aspect -> event.accept(dev.movingcastle.thaumichorizons.item.WispEssenceItem.of(aspect, 1))));
        }
    }
}
