package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.NodeHolds;
import dev.movingcastle.thaumichorizons.planar.plane.AspectTerms;
import dev.movingcastle.thaumichorizons.planar.plane.DustBlock;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneData;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneNames;
import dev.movingcastle.thaumichorizons.world.PlaneChunkGenerator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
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
    public static final DeferredRegister<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, ThaumicHorizons.MODID);
    /** The pocket dimension's generator, {@code thaumichorizons:pocket_plane} in the dimension JSON. */
    public static final DeferredHolder<com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.chunk.ChunkGenerator>,
            com.mojang.serialization.MapCodec<PlaneChunkGenerator>> POCKET_GENERATOR = CHUNK_GENERATORS.register("pocket_plane", () -> PlaneChunkGenerator.CODEC);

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

    // ---- H7-6: the Teleological Recombinator
    public static final DeferredBlock<dev.movingcastle.thaumichorizons.planar.recombinator.RecombinatorBlock> RECOMBINATOR = BLOCKS.register("recombinator",
            () -> new dev.movingcastle.thaumichorizons.planar.recombinator.RecombinatorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredItem<BlockItem> RECOMBINATOR_ITEM = ITEMS.registerSimpleBlockItem("recombinator", RECOMBINATOR, new Item.Properties());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumichorizons.planar.recombinator.RecombinatorBlockEntity>> RECOMBINATOR_BE =
            BLOCK_ENTITIES.register("recombinator", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumichorizons.planar.recombinator.RecombinatorBlockEntity::new,
                    RECOMBINATOR.get()).build(null));

    // ---- H7-2: the blocks the plane's passes place (the rest of the planar blocks are H7-3)
    /** The plane's shell: unbreakable, solid, animated texture. */
    public static final DeferredBlock<Block> PLANAR_BOUNDARY = BLOCKS.register("planar_boundary",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.STONE)));
    public static final DeferredBlock<DustBlock> DUST = BLOCKS.register("dust",
            () -> new DustBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.SAND).isViewBlocking((s, l, p) -> false)));
    public static final DeferredBlock<Block> BRAIN = BLOCKS.register("brain",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.5F).sound(SoundType.SLIME_BLOCK)));
    /** The six primal Infused Stones (decision 2a), in the order aer, terra, ignis, aqua, ordo, perditio; each drops essentia crystals of its primal. */
    public static final String[] PRIMAL_STONES = {"aer", "terra", "ignis", "aqua", "ordo", "perditio"};
    public static final Map<String, DeferredBlock<Block>> INFUSED_STONES = new LinkedHashMap<>();
    public static final Map<String, DeferredItem<BlockItem>> INFUSED_STONE_ITEMS = new LinkedHashMap<>();

    static {
        for (String primal : PRIMAL_STONES) {
            DeferredBlock<Block> b = BLOCKS.register("infused_stone_" + primal,
                    () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F, 6.0F).requiresCorrectToolForDrops()
                            .sound(SoundType.STONE).lightLevel(s -> 4)));
            INFUSED_STONES.put(primal, b);
            INFUSED_STONE_ITEMS.put(primal, ITEMS.registerSimpleBlockItem("infused_stone_" + primal, b, new Item.Properties()));
        }
    }

    public static final DeferredItem<BlockItem> PLANAR_BOUNDARY_ITEM = ITEMS.registerSimpleBlockItem("planar_boundary", PLANAR_BOUNDARY, new Item.Properties());
    public static final DeferredItem<BlockItem> DUST_ITEM = ITEMS.registerSimpleBlockItem("dust", DUST, new Item.Properties());
    public static final DeferredItem<BlockItem> BRAIN_ITEM = ITEMS.registerSimpleBlockItem("brain", BRAIN, new Item.Properties());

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
        modBus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent e) -> e.registerItem(
                com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities.CONTAINER,
                (stack, ctx) -> new dev.movingcastle.thaumichorizons.item.WispEssenceAspects(stack), WISP_ESSENCE.get()));
        THPlanarBlocks.register(modBus);
        THPlanarGate.register(modBus);
        dev.movingcastle.thaumichorizons.planar.plane.PlaneEffectsTicker.register();
        dev.movingcastle.thaumichorizons.planar.FossilPickup.register();
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> NodeHolds.clear());
        NeoForge.EVENT_BUS.addListener(dev.movingcastle.thaumichorizons.planar.WispDrops::onDrops);
        // H7-2: the pearl makes planes; the weight table reloads with datapacks; plane names reach every client
        dev.movingcastle.thaumichorizons.planar.VoidCraft.register(dev.movingcastle.thaumichorizons.planar.plane.PlaneCreation.INSTANCE);
        THCraft.register(modBus);
        CHUNK_GENERATORS.register(modBus);
        NeoForge.EVENT_BUS.addListener(dev.movingcastle.thaumichorizons.planar.plane.PlaneCommands::register);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.AddReloadListenerEvent e) -> {
            e.addListener(new AspectTerms.Reloader());
            e.addListener(new dev.movingcastle.thaumichorizons.planar.plane.TermGates.Reloader());
        });
        NeoForge.EVENT_BUS.addListener((ServerStartingEvent e) -> PlaneData.get(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> PlaneData.clearCurrent());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
                PlaneNames.send(player);
            }
        });
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(PLANAR_CONDUIT.get());
            event.accept(TRANSDUCTION_AMPLIFIER_ITEM.get());
            event.accept(VORTEX_ATTENUATOR_ITEM.get());
            event.accept(RECOMBINATOR_ITEM.get());
            event.accept(PLANAR_VORTEX_ITEM.get());
            event.accept(PLANAR_VORTEX_CREATIVE_ITEM.get());
            event.accept(PLANAR_BOUNDARY_ITEM.get());
            event.accept(DUST_ITEM.get());
            event.accept(BRAIN_ITEM.get());
            INFUSED_STONE_ITEMS.values().forEach(i -> event.accept(i.get()));
            // one wisp essence per aspect, as the essentia crystal is listed
            event.getParameters().holders().lookup(com.leclowndu93150.thaumaturge.api.aspect.IAspect.REGISTRY_KEY).ifPresent(aspects ->
                    aspects.listElements().forEach(aspect -> event.accept(dev.movingcastle.thaumichorizons.item.WispEssenceItem.of(aspect, 1))));
        }
    }
}
