package dev.movingcastle.thaumichorizons.registry;

import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.tools.AlchemiteBlock;
import dev.movingcastle.thaumichorizons.tools.BlastPhialItem;
import dev.movingcastle.thaumichorizons.tools.InjectorItem;
import dev.movingcastle.thaumichorizons.tools.InjectorMenu;
import dev.movingcastle.thaumichorizons.tools.LightOrbBlock;
import dev.movingcastle.thaumichorizons.tools.PrimedAlchemite;
import dev.movingcastle.thaumichorizons.tools.SyringeProjectile;
import dev.movingcastle.thaumichorizons.tools.ThrownBlastPhial;
import dev.movingcastle.thaumichorizons.tools.focus.DisintegrationEffect;
import dev.movingcastle.thaumichorizons.tools.focus.IlluminationEffect;
import dev.movingcastle.thaumichorizons.tools.focus.LiquefactionEffect;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * H5 cycle 1 (lane C): the Injector, Blast Phials, Alchemite and the Liquefaction / Disintegration / Illumination foci. Own registers,
 * wired by one line in {@link ThaumicHorizons} ({@link #register}); the creative tab entries arrive through
 * {@link BuildCreativeModeTabContentsEvent}, so {@code THItems}, {@code THBlocks}, {@code THEntities} and {@code THCreativeTabs} stay untouched.
 */
public final class THTools {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ThaumicHorizons.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<SpellBehaviorType<?>> BEHAVIORS = DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY, ThaumicHorizons.MODID);

    // ---------------------------------------------------------------- blast phials (original: itemSyringeHuman / itemSyringeInjection meta 1)
    /** Original "Blast Phial" meta 1 of the blood syringe: a phial of blood and gunpowder, the Seroconverter's input. */
    public static final DeferredItem<Item> BLAST_PHIAL_BLOOD = ITEMS.register("blast_phial_blood", () -> new Item(new Item.Properties()));
    /** The finished phial (the Seroconverter's output, hooked by id in the Seroconverter): carries vanilla potion contents. Not in the creative tab. */
    public static final DeferredItem<Item> BLAST_PHIAL = ITEMS.register("blast_phial", () -> new BlastPhialItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownBlastPhial>> THROWN_BLAST_PHIAL = ENTITIES.register("blast_phial",
            () -> EntityType.Builder.<ThrownBlastPhial>of(ThrownBlastPhial::new, MobCategory.MISC).sized(0.25F, 0.25F)
                    .clientTrackingRange(4).updateInterval(10).build("blast_phial"));

    // ---------------------------------------------------------------- injector
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ItemContainerContents>> INJECTOR_AMMO = COMPONENTS.register("injector_ammo",
            () -> DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());
    public static final DeferredItem<Item> INJECTOR = ITEMS.register("injector", () -> new InjectorItem(new Item.Properties().durability(1000)));
    public static final DeferredHolder<EntityType<?>, EntityType<SyringeProjectile>> SYRINGE = ENTITIES.register("syringe",
            () -> EntityType.Builder.<SyringeProjectile>of(SyringeProjectile::new, MobCategory.MISC).sized(0.5F, 0.5F)
                    .clientTrackingRange(4).updateInterval(20).build("syringe"));
    public static final DeferredHolder<MenuType<?>, MenuType<InjectorMenu>> INJECTOR_MENU =
            MENUS.register("injector", () -> IMenuTypeExtension.create(InjectorMenu::new));

    // ---------------------------------------------------------------- alchemite
    public static final DeferredBlock<AlchemiteBlock> ALCHEMITE = BLOCKS.register("alchemite", () -> new AlchemiteBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.7F, 1.0F).sound(SoundType.GRASS).lightLevel(s -> 7)
                    .ignitedByLava().isRedstoneConductor((s, l, p) -> false)));
    public static final DeferredItem<BlockItem> ALCHEMITE_ITEM = ITEMS.registerSimpleBlockItem("alchemite", ALCHEMITE, new Item.Properties());
    public static final DeferredHolder<EntityType<?>, EntityType<PrimedAlchemite>> PRIMED_ALCHEMITE = ENTITIES.register("primed_alchemite",
            () -> EntityType.Builder.<PrimedAlchemite>of(PrimedAlchemite::new, MobCategory.MISC).fireImmune().sized(0.98F, 0.98F)
                    .eyeHeight(0.15F).clientTrackingRange(10).updateInterval(10).build("primed_alchemite"));

    // ---------------------------------------------------------------- light orbs (Illumination focus); no items: placed by the spell only
    public static final DeferredBlock<LightOrbBlock> LIGHT_ORB = BLOCKS.register("light_orb", () -> new LightOrbBlock(orbProperties(), false));
    public static final DeferredBlock<LightOrbBlock> LIGHT_ORB_SOLAR = BLOCKS.register("light_orb_solar", () -> new LightOrbBlock(orbProperties(), true));

    // ---------------------------------------------------------------- spell behaviours (the part JSON in data/thaumichorizons/thaumaturge/spell_part wires them)
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<LiquefactionEffect>> LIQUEFACTION = BEHAVIORS.register("liquefaction",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, LiquefactionEffect.CODEC));
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<DisintegrationEffect>> DISINTEGRATION = BEHAVIORS.register("disintegration",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, DisintegrationEffect.CODEC));
    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<IlluminationEffect>> ILLUMINATION = BEHAVIORS.register("illumination",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, IlluminationEffect.CODEC));

    private THTools() {
    }

    private static BlockBehaviour.Properties orbProperties() {
        return BlockBehaviour.Properties.of().replaceable().noCollission().noOcclusion().strength(0.0F, 0.0F).sound(SoundType.WOOL)
                .lightLevel(s -> 14).noLootTable().pushReaction(PushReaction.DESTROY);
    }

    /** The one wiring line: {@code THTools.register(modBus)}. */
    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        MENUS.register(modBus);
        COMPONENTS.register(modBus);
        BEHAVIORS.register(modBus);
        modBus.addListener(THTools::tab);
        modBus.addListener(THTools::setup);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(BLAST_PHIAL_BLOOD.get());
            event.accept(INJECTOR.get());
            event.accept(ALCHEMITE_ITEM.get());
        }
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            DispenserBlock.registerProjectileBehavior(BLAST_PHIAL.get());
            DispenserBlock.registerBehavior(THItems.INJECTION.get(), new SyringeProjectile.Dispense());
            // original: the alchemite block burns and spreads fire like TNT (flammability 15 / 100)
            ((FireBlock) net.minecraft.world.level.block.Blocks.FIRE).setFlammable((Block) ALCHEMITE.get(), 15, 100);
        });
    }
}
