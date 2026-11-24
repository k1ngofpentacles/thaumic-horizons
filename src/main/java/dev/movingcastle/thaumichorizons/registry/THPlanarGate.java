package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.gate.GatePortalBlock;
import dev.movingcastle.thaumichorizons.planar.gate.GatewayBlock;
import dev.movingcastle.thaumichorizons.planar.gate.KeystoneItem;
import dev.movingcastle.thaumichorizons.planar.gate.ReceptacleBlock;
import dev.movingcastle.thaumichorizons.planar.gate.ReceptacleBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** H7-4: the Planar Keystone, the Keystone Receptacle, the open gateway's frame and portal blocks. */
public final class THPlanarGate {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicHorizons.MODID);

    /** Blank until it carries a {@code plane_key} component; stack size 1. */
    public static final DeferredItem<KeystoneItem> KEYSTONE = ITEMS.register("planar_keystone", () -> new KeystoneItem(new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<ReceptacleBlock> KEYSTONE_RECEPTACLE = BLOCKS.register("keystone_receptacle", () -> new ReceptacleBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F, 2.5F).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> KEYSTONE_RECEPTACLE_ITEM = ITEMS.registerSimpleBlockItem("keystone_receptacle", KEYSTONE_RECEPTACLE,
            new Item.Properties());
    /** The frame cells of an open gateway: hardness 2.5, no drops, no item (the original's pick block was air). */
    public static final DeferredBlock<GatewayBlock> GATEWAY = BLOCKS.register("planar_gateway", () -> new GatewayBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.5F, 2.5F).sound(SoundType.STONE).noLootTable()));
    /** The portal pane: no collision, translucent, unbreakable (the original called setBlockUnbreakable). */
    public static final DeferredBlock<GatePortalBlock> PORTAL = BLOCKS.register("planar_portal", () -> new GatePortalBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).noCollission().noOcclusion().noLootTable()
                    .sound(SoundType.GLASS).isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReceptacleBlockEntity>> RECEPTACLE_BE = BLOCK_ENTITIES.register("keystone_receptacle",
            () -> BlockEntityType.Builder.of(ReceptacleBlockEntity::new, KEYSTONE_RECEPTACLE.get()).build(null));

    private THPlanarGate() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(THPlanarGate::tab);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(KEYSTONE.get());
            event.accept(KEYSTONE_RECEPTACLE_ITEM.get());
        }
    }
}
