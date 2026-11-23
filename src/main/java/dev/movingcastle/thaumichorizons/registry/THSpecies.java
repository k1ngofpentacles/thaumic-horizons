package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.species.ChocolateBucketItem;
import dev.movingcastle.thaumichorizons.species.ChocolateCow;
import dev.movingcastle.thaumichorizons.species.ChromaticSheep;
import dev.movingcastle.thaumichorizons.species.Ember;
import dev.movingcastle.thaumichorizons.species.Endersteed;
import dev.movingcastle.thaumichorizons.species.Familiar;
import dev.movingcastle.thaumichorizons.species.GoldChicken;
import dev.movingcastle.thaumichorizons.species.Gravekeeper;
import dev.movingcastle.thaumichorizons.species.GuardianPanther;
import dev.movingcastle.thaumichorizons.species.LunarWolf;
import dev.movingcastle.thaumichorizons.species.NetherHound;
import dev.movingcastle.thaumichorizons.species.Nightmare;
import dev.movingcastle.thaumichorizons.species.OreBoar;
import dev.movingcastle.thaumichorizons.species.ScholarChicken;
import dev.movingcastle.thaumichorizons.species.SelfShearingSheep;
import dev.movingcastle.thaumichorizons.species.Seawolf;
import dev.movingcastle.thaumichorizons.species.Sheeder;
import dev.movingcastle.thaumichorizons.species.Taintfeeder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * H3-1: the species infusions of cow, sheep, pig and chicken. Their entity types (vanilla-class subclasses, the original ids
 * 2, 3, 7, 9, 10, 11, 12, 29), spawn eggs, the chocolate items and block, the two eggs and the research icon items.
 */
public final class THSpecies {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);

    private static DeferredHolder<EntityType<?>, EntityType<ChocolateCow>> cow(String name, EntityType.EntityFactory<ChocolateCow> f) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.CREATURE).sized(0.9F, 1.4F).eyeHeight(1.3F)
                .passengerAttachments(1.36875F).clientTrackingRange(10).build(name));
    }

    private static <T extends Sheep> DeferredHolder<EntityType<?>, EntityType<T>> sheep(String name, EntityType.EntityFactory<T> f) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.CREATURE).sized(0.9F, 1.3F).eyeHeight(1.235F)
                .passengerAttachments(1.2375F).clientTrackingRange(10).build(name));
    }

    private static <T extends Chicken> DeferredHolder<EntityType<?>, EntityType<T>> chicken(String name, EntityType.EntityFactory<T> f) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.CREATURE).sized(0.4F, 0.7F).eyeHeight(0.644F)
                .passengerAttachments(new net.minecraft.world.phys.Vec3(0.0, 0.7, -0.1)).clientTrackingRange(10).build(name));
    }

    private static <T extends Pig> DeferredHolder<EntityType<?>, EntityType<T>> pig(String name, EntityType.EntityFactory<T> f) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.CREATURE).sized(0.9F, 0.9F)
                .passengerAttachments(0.86875F).clientTrackingRange(10).build(name));
    }

    public static final DeferredHolder<EntityType<?>, EntityType<ChocolateCow>> CHOCOLATE_COW = cow("chocolate_cow", ChocolateCow::new);
    public static final DeferredHolder<EntityType<?>, EntityType<ChromaticSheep>> CHROMATIC_SHEEP = sheep("chromatic_sheep", ChromaticSheep::new);
    public static final DeferredHolder<EntityType<?>, EntityType<SelfShearingSheep>> SELF_SHEARING_SHEEP =
            sheep("self_shearing_sheep", SelfShearingSheep::new);
    /** Spider-sized, but a CREATURE: it is livestock, not a monster, even though it extends Spider (decision J-sheeder). */
    public static final DeferredHolder<EntityType<?>, EntityType<Sheeder>> SHEEDER = ENTITIES.register("sheeder",
            () -> EntityType.Builder.of(Sheeder::new, MobCategory.CREATURE).sized(1.4F, 0.9F).eyeHeight(0.65F)
                    .passengerAttachments(0.765F).clientTrackingRange(8).build("sheeder"));
    public static final DeferredHolder<EntityType<?>, EntityType<ScholarChicken>> SCHOLAR_CHICKEN = chicken("scholar_chicken", ScholarChicken::new);
    public static final DeferredHolder<EntityType<?>, EntityType<GoldChicken>> GOLD_CHICKEN = chicken("gold_chicken", GoldChicken::new);
    public static final DeferredHolder<EntityType<?>, EntityType<OreBoar>> ORE_BOAR = pig("ore_boar", OreBoar::new);
    public static final DeferredHolder<EntityType<?>, EntityType<Taintfeeder>> TAINTFEEDER = pig("taintfeeder", Taintfeeder::new);

    // ------------------------------------------------------------------ H3-2: cat, dog and horse lines
    private static <T extends Cat> DeferredHolder<EntityType<?>, EntityType<T>> cat(String name, EntityType.EntityFactory<T> f, float w, float h, float eye) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(f, MobCategory.CREATURE).sized(w, h).eyeHeight(eye)
                .passengerAttachments(0.5125F).clientTrackingRange(8).build(name));
    }

    private static <T extends Wolf> DeferredHolder<EntityType<?>, EntityType<T>> wolf(String name, EntityType.EntityFactory<T> f, boolean fireProof) {
        return ENTITIES.register(name, () -> {
            EntityType.Builder<T> b = EntityType.Builder.of(f, MobCategory.CREATURE).sized(0.6F, 0.85F).eyeHeight(0.68F)
                    .passengerAttachments(new net.minecraft.world.phys.Vec3(0.0, 0.81875, -0.0625)).clientTrackingRange(10);
            return (fireProof ? b.fireImmune() : b).build(name);
        });
    }

    private static <T extends Horse> DeferredHolder<EntityType<?>, EntityType<T>> horse(String name, EntityType.EntityFactory<T> f, boolean fireProof) {
        return ENTITIES.register(name, () -> {
            EntityType.Builder<T> b = EntityType.Builder.of(f, MobCategory.CREATURE).sized(1.3964844F, 1.6F).eyeHeight(1.52F)
                    .passengerAttachments(1.44375F).clientTrackingRange(10);
            return (fireProof ? b.fireImmune() : b).build(name);
        });
    }

    /** Original size 1.2 x 1.6 (a human-sized cat); the renderer draws it twice the cat's size. */
    public static final DeferredHolder<EntityType<?>, EntityType<GuardianPanther>> GUARDIAN_PANTHER =
            cat("guardian_panther", GuardianPanther::new, 1.2F, 1.6F, 1.0F);
    public static final DeferredHolder<EntityType<?>, EntityType<Gravekeeper>> GRAVEKEEPER = cat("gravekeeper", Gravekeeper::new, 0.6F, 0.7F, 0.35F);
    public static final DeferredHolder<EntityType<?>, EntityType<Familiar>> FAMILIAR = cat("familiar", Familiar::new, 0.6F, 0.7F, 0.35F);
    public static final DeferredHolder<EntityType<?>, EntityType<Seawolf>> SEAWOLF = wolf("seawolf", Seawolf::new, false);
    public static final DeferredHolder<EntityType<?>, EntityType<LunarWolf>> LUNAR_WOLF = wolf("lunar_wolf", LunarWolf::new, false);
    public static final DeferredHolder<EntityType<?>, EntityType<NetherHound>> NETHER_HOUND = wolf("nether_hound", NetherHound::new, true);
    public static final DeferredHolder<EntityType<?>, EntityType<Endersteed>> ENDERSTEED = horse("endersteed", Endersteed::new, false);
    public static final DeferredHolder<EntityType<?>, EntityType<Nightmare>> NIGHTMARE = horse("nightmare", Nightmare::new, true);
    /** The Nether Hound's flame: an invisible missile (the jet is drawn by its flame particles). */
    public static final DeferredHolder<EntityType<?>, EntityType<Ember>> EMBER = ENTITIES.register("ember",
            () -> EntityType.Builder.<Ember>of(Ember::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(2).build("ember"));

    /** The shared item rule: the spawn eggs of the species, with the original primary colour and its purple secondary. */
    public static final Map<String, DeferredItem<DeferredSpawnEggItem>> EGGS = new LinkedHashMap<>();
    /** name -> original primary colour (the original showed only the purple secondary: bug fix, the real colours). */
    private static final int PURPLE = 0xA500FF;

    private static void egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int primary) {
        EGGS.put(name, ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, primary, PURPLE, new Item.Properties())));
    }

    static {
        egg("chocolate_cow", CHOCOLATE_COW, 8667136);
        egg("chromatic_sheep", CHROMATIC_SHEEP, 16777215);
        egg("self_shearing_sheep", SELF_SHEARING_SHEEP, 16777215);
        egg("sheeder", SHEEDER, 16777215);
        egg("scholar_chicken", SCHOLAR_CHICKEN, 0);
        egg("gold_chicken", GOLD_CHICKEN, 13873152);
        egg("ore_boar", ORE_BOAR, 9671571);
        egg("taintfeeder", TAINTFEEDER, 3801179);
        egg("guardian_panther", GUARDIAN_PANTHER, 16761600);
        egg("gravekeeper", GRAVEKEEPER, 16776960);
        egg("familiar", FAMILIAR, 0);
        egg("seawolf", SEAWOLF, 32);
        egg("nether_hound", NETHER_HOUND, 16714752);
        egg("lunar_wolf", LUNAR_WOLF, 16777215);
        egg("endersteed", ENDERSTEED, 10813695);
        egg("nightmare", NIGHTMARE, 16777215);
    }

    // ------------------------------------------------------------------ chocolate, eggs, research icons
    public static final DeferredItem<ChocolateBucketItem> CHOCOLATE_BUCKET = ITEMS.register("chocolate_bucket",
            () -> new ChocolateBucketItem(new Item.Properties().stacksTo(1).craftRemainder(net.minecraft.world.item.Items.BUCKET)));
    /** Original {@code ItemBarChocolate}: ItemFood(1, 2.0F): the modifier maps straight onto the 1.21 builder. */
    public static final DeferredItem<Item> CHOCOLATE_BAR = ITEMS.register("chocolate_bar",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(2.0F).build())));
    /** Original {@code ItemIceCream}: ItemFood(3, 4.0F). */
    public static final DeferredItem<Item> CHOCOLATE_ICE_CREAM = ITEMS.register("chocolate_ice_cream",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(4.0F).build())));
    public static final DeferredBlock<Block> CHOCOLATE_BLOCK = BLOCKS.registerBlock("chocolate_block", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.5F, 0.5F).sound(SoundType.WOOL));
    public static final DeferredItem<BlockItem> CHOCOLATE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("chocolate_block", CHOCOLATE_BLOCK);
    public static final DeferredItem<Item> TENEBROUS_EGG = ITEMS.register("tenebrous_egg", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> GOLDEN_EGG = ITEMS.register("golden_egg", () -> new Item(new Item.Properties().stacksTo(16)));

    /** The original's {@code itemDummy} metas 0-3 and 8: icons of the research entries (never obtainable). */
    public static final Map<String, DeferredItem<Item>> ICONS = new LinkedHashMap<>();

    static {
        for (String n : new String[]{"cow", "sheep", "chicken", "pig", "spider", "cat", "wolf", "horse"}) {
            ICONS.put(n, ITEMS.register("species_" + n, () -> new Item(new Item.Properties().stacksTo(1))));
        }
    }

    private THSpecies() {
    }

    /** Called once from the mod constructor. */
    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener(THSpecies::attributes);
        modBus.addListener(THSpecies::tabs);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(CHOCOLATE_COW.get(), Cow.createAttributes().build());
        event.put(CHROMATIC_SHEEP.get(), Sheep.createAttributes().build());
        event.put(SELF_SHEARING_SHEEP.get(), Sheep.createAttributes().build());
        event.put(SHEEDER.get(), Spider.createAttributes().build());
        event.put(SCHOLAR_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(GOLD_CHICKEN.get(), Chicken.createAttributes().build());
        event.put(ORE_BOAR.get(), Pig.createAttributes().build());
        event.put(TAINTFEEDER.get(), Pig.createAttributes().build());
        event.put(GUARDIAN_PANTHER.get(), GuardianPanther.createAttributes().build());
        event.put(GRAVEKEEPER.get(), Gravekeeper.createAttributes().build());
        event.put(FAMILIAR.get(), Cat.createAttributes().build());
        event.put(SEAWOLF.get(), Wolf.createAttributes().build());
        event.put(LUNAR_WOLF.get(), Wolf.createAttributes().build());
        event.put(NETHER_HOUND.get(), Wolf.createAttributes().build());
        event.put(ENDERSTEED.get(), AbstractHorse.createBaseHorseAttributes().build());
        event.put(NIGHTMARE.get(), AbstractHorse.createBaseHorseAttributes().build());
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            EGGS.values().forEach(e -> event.accept(e.get()));
            event.accept(CHOCOLATE_BUCKET.get());
            event.accept(CHOCOLATE_BAR.get());
            event.accept(CHOCOLATE_ICE_CREAM.get());
            event.accept(CHOCOLATE_BLOCK_ITEM.get());
            event.accept(TENEBROUS_EGG.get());
            event.accept(GOLDEN_EGG.get());
        }
    }
}
