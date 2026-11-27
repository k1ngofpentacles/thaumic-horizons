package dev.movingcastle.thaumichorizons.registry;

import com.mojang.serialization.Codec;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.boat.ArcaneBoatItem;
import dev.movingcastle.thaumichorizons.boat.GreatwoodBoat;
import dev.movingcastle.thaumichorizons.boat.ThaumiumBoat;
import dev.movingcastle.thaumichorizons.lens.EvanescentBlock;
import dev.movingcastle.thaumichorizons.lens.LensCaseItem;
import dev.movingcastle.thaumichorizons.lens.LensCaseMenu;
import dev.movingcastle.thaumichorizons.lens.LensItem;
import dev.movingcastle.thaumichorizons.lens.LensType;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** H5 cycle 2: the arcane lenses, the Lens Case, the Evanescent block and the Greatwood and Thaumium boats. */
public final class THLens {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ThaumicHorizons.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ThaumicHorizons.MODID);

    /** On the goggles: the id of the socketed lens. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LENS = COMPONENTS.register("lens",
            () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).cacheEncoding().build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> CASE_CONTENTS = COMPONENTS.register("lens_case",
            () -> DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());

    /** True while the night vision on a player is the lenses' own (so a real potion is never taken away). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> NV_OURS = ATTACHMENTS.register("lens_night_vision",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build());

    public static final Map<LensType, DeferredItem<LensItem>> LENSES = new EnumMap<>(LensType.class);

    static {
        for (LensType type : LensType.values()) {
            LENSES.put(type, ITEMS.register("lens_" + type.id, () -> new LensItem(new Item.Properties(), type)));
        }
    }

    public static final DeferredItem<LensCaseItem> LENS_CASE = ITEMS.register("lens_case", () -> new LensCaseItem(new Item.Properties()));
    public static final DeferredHolder<MenuType<?>, MenuType<LensCaseMenu>> CASE_MENU =
            MENUS.register("lens_case", () -> IMenuTypeExtension.create(LensCaseMenu::new));

    public static final DeferredBlock<EvanescentBlock> EVANESCENT = BLOCKS.register("evanescent", () -> new EvanescentBlock(
            BlockBehaviour.Properties.of().noOcclusion().lightLevel(s -> 6).strength(1.0F).sound(SoundType.GLASS).noLootTable()
                    .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)));

    public static final DeferredHolder<EntityType<?>, EntityType<GreatwoodBoat>> GREATWOOD_BOAT = ENTITIES.register("greatwood_boat",
            () -> EntityType.Builder.<GreatwoodBoat>of(GreatwoodBoat::new, MobCategory.MISC).sized(1.375F, 0.5625F).eyeHeight(0.5625F)
                    .clientTrackingRange(10).build("greatwood_boat"));
    public static final DeferredHolder<EntityType<?>, EntityType<ThaumiumBoat>> THAUMIUM_BOAT = ENTITIES.register("thaumium_boat",
            () -> EntityType.Builder.<ThaumiumBoat>of(ThaumiumBoat::new, MobCategory.MISC).sized(1.375F, 0.5625F).eyeHeight(0.5625F)
                    .fireImmune().clientTrackingRange(10).build("thaumium_boat"));
    public static final DeferredItem<ArcaneBoatItem> GREATWOOD_BOAT_ITEM = ITEMS.register("greatwood_boat",
            () -> new ArcaneBoatItem(new Item.Properties(), GREATWOOD_BOAT));
    public static final DeferredItem<ArcaneBoatItem> THAUMIUM_BOAT_ITEM = ITEMS.register("thaumium_boat",
            () -> new ArcaneBoatItem(new Item.Properties().fireResistant(), THAUMIUM_BOAT));

    private THLens() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        COMPONENTS.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(THLens::tab);
        modBus.addListener(THLens::setup);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            for (LensType type : LensType.values()) {
                event.accept(LENSES.get(type).get());
            }
            event.accept(LENS_CASE.get());
            event.accept(GREATWOOD_BOAT_ITEM.get());
            event.accept(THAUMIUM_BOAT_ITEM.get());
        }
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            DispenserBlock.registerBehavior(GREATWOOD_BOAT_ITEM.get(), new ArcaneBoatItem.Dispense(GREATWOOD_BOAT));
            DispenserBlock.registerBehavior(THAUMIUM_BOAT_ITEM.get(), new ArcaneBoatItem.Dispense(THAUMIUM_BOAT));
            // soft dependency: the vat as an Infusion Claw target; the compat class is not resolved without Gadomancy
            if (net.neoforged.fml.ModList.get().isLoaded("gadomancy")) {
                dev.movingcastle.thaumichorizons.compat.gadomancy.GadomancyCompat.init();
            }
        });
    }
}
