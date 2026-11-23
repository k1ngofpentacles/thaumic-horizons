package dev.movingcastle.thaumichorizons.registry;

import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.vat.VatBlock;
import dev.movingcastle.thaumichorizons.vat.VatBlockEntity;
import dev.movingcastle.thaumichorizons.vat.VatInletBlockEntity;
import dev.movingcastle.thaumichorizons.vat.VatInteriorBlock;
import dev.movingcastle.thaumichorizons.vat.VatMenu;
import dev.movingcastle.thaumichorizons.vat.VatSolidBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** H1-3: the Curative Vat (blocks, block entities, menu). Own registers so lane merges stay clean. */
public final class THVat {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ThaumicHorizons.MODID);

    /** Glass shell (the two middle layers' ring). */
    public static final DeferredBlock<VatBlock> VAT = BLOCKS.registerBlock("vat", VatBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(3.0F, 15.0F).sound(SoundType.GLASS)
                    .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).noLootTable());
    /** Planks shell with a role: connector, shell, base centre, controller. */
    public static final DeferredBlock<VatSolidBlock> VAT_SOLID = BLOCKS.registerBlock("vat_solid", VatSolidBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F, 15.0F).sound(SoundType.WOOD).noLootTable());
    /** The water column; draws as vanilla water and refills the air of whoever is inside. */
    public static final DeferredBlock<VatInteriorBlock> VAT_INTERIOR = BLOCKS.registerBlock("vat_interior", VatInteriorBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WATER).strength(3.0F, 15.0F).noCollission().noOcclusion().noLootTable());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VatBlockEntity>> CONTROLLER = BLOCK_ENTITIES.register("vat",
            () -> BlockEntityType.Builder.of(VatBlockEntity::new, VAT_SOLID.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VatInletBlockEntity>> INLET = BLOCK_ENTITIES.register("vat_inlet",
            () -> BlockEntityType.Builder.of(VatInletBlockEntity::new, VAT_SOLID.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<VatMenu>> MENU = MENUS.register("vat",
            () -> IMenuTypeExtension.create(VatMenu::new));

    private THVat() {
    }

    /** Called once from the mod constructor. */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(THVat::capabilities);
    }

    private static void capabilities(RegisterCapabilitiesEvent event) {
        EssentiaCapabilities.registerConduit(event, INLET.get(), (be, side) -> be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INLET.get(), (be, side) -> be.items());
    }
}
