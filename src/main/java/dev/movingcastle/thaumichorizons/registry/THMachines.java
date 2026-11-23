package dev.movingcastle.thaumichorizons.registry;

import com.leclowndu93150.thaumaturge.api.aura.VisRelayCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.machine.EssentiaDynamoBlock;
import dev.movingcastle.thaumichorizons.machine.EssentiaDynamoBlockEntity;
import dev.movingcastle.thaumichorizons.machine.EtherealShardBlock;
import dev.movingcastle.thaumichorizons.machine.EtherealShardBlockEntity;
import dev.movingcastle.thaumichorizons.machine.MachineEffects;
import dev.movingcastle.thaumichorizons.machine.NodeMonitorBlock;
import dev.movingcastle.thaumichorizons.machine.NodeMonitorBlockEntity;
import dev.movingcastle.thaumichorizons.machine.VisDynamoBlock;
import dev.movingcastle.thaumichorizons.machine.VisDynamoBlockEntity;
import dev.movingcastle.thaumichorizons.machine.VisDynamoMenu;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * H6-1 (the Balanced Shard and the vis machines): own registers, wired by one line in {@link ThaumicHorizons}
 * ({@link #register}); the creative tab entries arrive through {@link BuildCreativeModeTabContentsEvent}.
 */
public final class THMachines {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ThaumicHorizons.MODID);
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ThaumicHorizons.MODID);

    /** Shapeless from one essentia crystal of each primal; item tag {@code c:balanced_shards} (other mods use it). */
    public static final DeferredItem<Item> BALANCED_SHARD = ITEMS.register("balanced_shard", () -> new Item(new Item.Properties()));

    public static final DeferredBlock<VisDynamoBlock> VIS_DYNAMO = BLOCKS.register("vis_dynamo",
            () -> new VisDynamoBlock(dynamo()));
    public static final DeferredBlock<EssentiaDynamoBlock> ESSENTIA_DYNAMO = BLOCKS.register("essentia_dynamo",
            () -> new EssentiaDynamoBlock(dynamo()));
    public static final DeferredBlock<NodeMonitorBlock> NODE_MONITOR = BLOCKS.register("node_monitor",
            () -> new NodeMonitorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.7F, 1.0F).sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredBlock<EtherealShardBlock> ETHEREAL_SHARD = BLOCKS.register("ethereal_shard",
            () -> new EtherealShardBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.7F, 1.0F).sound(SoundType.GLASS)
                    .lightLevel(s -> 7).noOcclusion()));

    public static final DeferredItem<BlockItem> VIS_DYNAMO_ITEM = ITEMS.registerSimpleBlockItem("vis_dynamo", VIS_DYNAMO, new Item.Properties());
    public static final DeferredItem<BlockItem> ESSENTIA_DYNAMO_ITEM = ITEMS.registerSimpleBlockItem("essentia_dynamo", ESSENTIA_DYNAMO, new Item.Properties());
    public static final DeferredItem<BlockItem> NODE_MONITOR_ITEM = ITEMS.registerSimpleBlockItem("node_monitor", NODE_MONITOR, new Item.Properties());
    public static final DeferredItem<BlockItem> ETHEREAL_SHARD_ITEM = ITEMS.registerSimpleBlockItem("ethereal_shard", ETHEREAL_SHARD, new Item.Properties());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VisDynamoBlockEntity>> VIS_DYNAMO_BE = BLOCK_ENTITIES.register("vis_dynamo",
            () -> BlockEntityType.Builder.of(VisDynamoBlockEntity::new, VIS_DYNAMO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EssentiaDynamoBlockEntity>> ESSENTIA_DYNAMO_BE = BLOCK_ENTITIES.register("essentia_dynamo",
            () -> BlockEntityType.Builder.of(EssentiaDynamoBlockEntity::new, ESSENTIA_DYNAMO.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NodeMonitorBlockEntity>> NODE_MONITOR_BE = BLOCK_ENTITIES.register("node_monitor",
            () -> BlockEntityType.Builder.of(NodeMonitorBlockEntity::new, NODE_MONITOR.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EtherealShardBlockEntity>> ETHEREAL_SHARD_BE = BLOCK_ENTITIES.register("ethereal_shard",
            () -> BlockEntityType.Builder.of(EtherealShardBlockEntity::new, ETHEREAL_SHARD.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<VisDynamoMenu>> VIS_DYNAMO_MENU =
            MENUS.register("vis_dynamo", () -> IMenuTypeExtension.create(VisDynamoMenu::new));

    public static final Holder<MobEffect> VIS_BOOST = EFFECTS.register("vis_boost", MachineEffects.VisBoost::new);
    public static final Holder<MobEffect> VIS_GENERATION = EFFECTS.register("vis_generation", MachineEffects.VisGeneration::new);
    public static final Holder<MobEffect> ITEM_VACUUM = EFFECTS.register("item_vacuum", MachineEffects.ItemVacuum::new);
    public static final Holder<MobEffect> STATIC_SHOCK = EFFECTS.register("static_shock", MachineEffects.StaticShock::new);
    public static final Holder<MobEffect> PHOTOSYNTHESIS = EFFECTS.register("photosynthesis", MachineEffects.Photosynthesis::new);

    private THMachines() {
    }

    private static BlockBehaviour.Properties dynamo() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(0.7F, 1.0F).sound(SoundType.METAL).lightLevel(s -> 7).noOcclusion();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        EFFECTS.register(modBus);
        modBus.addListener(THMachines::tab);
        modBus.addListener(THMachines::capabilities);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(BALANCED_SHARD.get());
            event.accept(VIS_DYNAMO_ITEM.get());
            event.accept(ESSENTIA_DYNAMO_ITEM.get());
            event.accept(NODE_MONITOR_ITEM.get());
            event.accept(ETHEREAL_SHARD_ITEM.get());
        }
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(VisRelayCapabilities.SOURCE, VIS_DYNAMO_BE.get(), (be, ctx) -> be.output());
        event.registerBlockEntity(VisRelayCapabilities.SOURCE, ESSENTIA_DYNAMO_BE.get(), (be, ctx) -> be.output());
        EssentiaCapabilities.registerConduit(event, ESSENTIA_DYNAMO_BE.get(), (be, side) -> be);
    }
}
