package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.block.CrystalBlock;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudBlock;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudBolt;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudControllers;
import dev.movingcastle.thaumichorizons.planar.cloud.CloudKind;
import dev.movingcastle.thaumichorizons.planar.block.FossilBlock;
import dev.movingcastle.thaumichorizons.planar.block.SpikeBlock;
import dev.movingcastle.thaumichorizons.planar.entity.MeatSlime;
import dev.movingcastle.thaumichorizons.planar.entity.MedSlime;
import dev.movingcastle.thaumichorizons.planar.entity.VoltSlime;
import dev.movingcastle.thaumichorizons.planar.entity.MercurialSlime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Monster;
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

/** H7-3a: the blocks and mobs of the plane's finished passes (eyes, bones, flesh, spikes, crystals, the Deep Crystal, the Primordial Fossil, two slimes). */
public final class THPlanarBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumicHorizons.MODID);
    /** Every block's item, by block name (creative tab order). */
    public static final Map<String, DeferredItem<BlockItem>> BLOCK_ITEMS = new LinkedHashMap<>();

    /** The sixteen dye names in the original's metadata order. */
    public static final List<String> DYES = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "light_gray", "cyan", "purple",
            "blue", "brown", "green", "red", "black");
    private static final MapColor[] DYE_COLOURS = {MapColor.SNOW, MapColor.COLOR_ORANGE, MapColor.COLOR_MAGENTA, MapColor.COLOR_LIGHT_BLUE, MapColor.COLOR_YELLOW,
            MapColor.COLOR_LIGHT_GREEN, MapColor.COLOR_PINK, MapColor.COLOR_GRAY, MapColor.COLOR_LIGHT_GRAY, MapColor.COLOR_CYAN, MapColor.COLOR_PURPLE,
            MapColor.COLOR_BLUE, MapColor.COLOR_BROWN, MapColor.COLOR_GREEN, MapColor.COLOR_RED, MapColor.COLOR_BLACK};

    /** Eye Cluster: 0.5 / 0.5, drops spider eyes. */
    public static final DeferredBlock<Block> EYE_CLUSTER = block("eye_cluster",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(0.5F).sound(SoundType.SLIME_BLOCK)));
    /** Bone: 2.5 / 2.5, drops bones. */
    public static final DeferredBlock<Block> BONE = block("bone",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(2.5F).sound(SoundType.BONE_BLOCK).requiresCorrectToolForDrops()));
    /** Lump of Flesh: 0.5 / 0.5, drops flesh (the original dropped bones). */
    public static final DeferredBlock<Block> LUMP_OF_FLESH = block("lump_of_flesh",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).strength(0.5F).sound(SoundType.SLIME_BLOCK)));
    public static final DeferredBlock<SpikeBlock> METAL_SPIKE = block("metal_spike", () -> new SpikeBlock(spikeProperties(MapColor.METAL, SoundType.METAL)));
    public static final DeferredBlock<SpikeBlock> WOODEN_SPIKE = block("wooden_spike", () -> new SpikeBlock(spikeProperties(MapColor.WOOD, SoundType.WOOD)));
    public static final DeferredBlock<SpikeBlock> TOOTH = block("tooth", () -> new SpikeBlock(spikeProperties(MapColor.SAND, SoundType.BONE_BLOCK)));
    /** The sixteen dye Crystals: 1.75 / 0.5. */
    public static final Map<String, DeferredBlock<CrystalBlock>> CRYSTALS = new LinkedHashMap<>();

    static {
        for (int i = 0; i < DYES.size(); i++) {
            MapColor colour = DYE_COLOURS[i];
            CRYSTALS.put(DYES.get(i), block("crystal_" + DYES.get(i), () -> new CrystalBlock(BlockBehaviour.Properties.of().mapColor(colour)
                    .strength(1.75F, 0.5F).sound(SoundType.GLASS).noOcclusion().requiresCorrectToolForDrops())));
        }
    }

    /**
     * Balanced Crystal Cluster (TC4 mixed cluster): the host's cluster numbers (hardness 0.25, crystal sound, destroyed by pistons), light 7
     * (TC4 0.5), crafted only (no world generation). Drops one essentia crystal of each primal.
     */
    public static final DeferredBlock<dev.movingcastle.thaumichorizons.planar.block.BalancedClusterBlock> BALANCED_CRYSTAL_CLUSTER = block("balanced_crystal_cluster",
            () -> new dev.movingcastle.thaumichorizons.planar.block.BalancedClusterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.25F)
                    .sound(com.leclowndu93150.thaumaturge.registry.TTSoundTypes.CRYSTAL).lightLevel(s -> 7).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));

    /** Deep Crystal: 2.0, light 15, animated texture. */
    public static final DeferredBlock<CrystalBlock> DEEP_CRYSTAL = block("deep_crystal",
            () -> new CrystalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIAMOND).strength(2.0F).sound(SoundType.AMETHYST).lightLevel(s -> 15)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** The ten planar clouds (H7-3b): unbreakable, no collision, not opaque, light 15 for the glowing kinds, cloth sound. */
    public static final Map<CloudKind, DeferredBlock<CloudBlock>> CLOUDS = new LinkedHashMap<>();

    static {
        for (CloudKind kind : CloudKind.values()) {
            CLOUDS.put(kind, block(kind.blockName(), () -> new CloudBlock(kind, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(-1.0F, 3600000.0F).sound(SoundType.WOOL).noCollission().noOcclusion().isViewBlocking((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false).isValidSpawn((s, l, p, t) -> false)
                    .lightLevel(s -> kind.glow() ? 15 : 0))));
        }
    }

    /** Unidentifiable Meat (original {@code meatTH}, food 3 / 0.3) and its cooked form (7 / 0.7): what a Tumorous Cloud sheds most. */
    public static final DeferredItem<Item> UNIDENTIFIABLE_MEAT = ITEMS.register("unidentifiable_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())));
    public static final DeferredItem<Item> UNIDENTIFIABLE_COOKED_MEAT = ITEMS.register("unidentifiable_cooked_meat",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.7F).build())));

    /** Unidentifiable Meat Nugget (original {@code itemMeatNugget}, food 1 / 0.1): the infernal furnace bonus of the meat; in {@code thaumaturge:meat_chunks}. */
    public static final DeferredItem<Item> MEAT_NUGGET = ITEMS.register("meat_nugget",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).build())));

    /** The finite lightning bolt of the Thunder and Animus Clouds (vanilla lightning with a synced length). */
    public static final DeferredHolder<EntityType<?>, EntityType<CloudBolt>> CLOUD_BOLT = ENTITIES.register("cloud_bolt",
            () -> EntityType.Builder.<CloudBolt>of(CloudBolt::new, MobCategory.MISC).noSave().sized(0.0F, 0.0F).clientTrackingRange(16)
                    .updateInterval(Integer.MAX_VALUE).build("cloud_bolt"));

    /** Primordial Fossil: 10 / 10. */
    public static final DeferredBlock<FossilBlock> PRIMORDIAL_FOSSIL = block("primordial_fossil",
            () -> new FossilBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(10.0F).sound(SoundType.BONE_BLOCK).requiresCorrectToolForDrops()));

    public static final DeferredHolder<EntityType<?>, EntityType<MeatSlime>> MEAT_SLIME = ENTITIES.register("meat_slime",
            () -> EntityType.Builder.<MeatSlime>of(MeatSlime::new, MobCategory.MONSTER).sized(0.52F, 0.52F).eyeHeight(0.325F).spawnDimensionsScale(4.0F)
                    .clientTrackingRange(10).build("meat_slime"));
    public static final DeferredHolder<EntityType<?>, EntityType<MercurialSlime>> MERCURIAL_SLIME = ENTITIES.register("mercurial_slime",
            () -> EntityType.Builder.<MercurialSlime>of(MercurialSlime::new, MobCategory.MONSTER).sized(0.52F, 0.52F).eyeHeight(0.325F).spawnDimensionsScale(4.0F)
                    .clientTrackingRange(10).build("mercurial_slime"));
    /** Volt and Med Slime (H8): spawn egg only, no natural or plane spawn (user, 2026-11-30). */
    public static final DeferredHolder<EntityType<?>, EntityType<VoltSlime>> VOLT_SLIME = ENTITIES.register("volt_slime",
            () -> EntityType.Builder.<VoltSlime>of(VoltSlime::new, MobCategory.MONSTER).sized(0.52F, 0.52F).eyeHeight(0.325F).spawnDimensionsScale(4.0F)
                    .clientTrackingRange(10).build("volt_slime"));
    public static final DeferredHolder<EntityType<?>, EntityType<MedSlime>> MED_SLIME = ENTITIES.register("med_slime",
            () -> EntityType.Builder.<MedSlime>of(MedSlime::new, MobCategory.MONSTER).sized(0.52F, 0.52F).eyeHeight(0.325F).spawnDimensionsScale(4.0F)
                    .clientTrackingRange(10).build("med_slime"));
    public static final DeferredItem<DeferredSpawnEggItem> VOLT_SLIME_EGG = ITEMS.register("volt_slime_spawn_egg",
            () -> new DeferredSpawnEggItem(VOLT_SLIME, 0xB9E43E, 0x23AEAC, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> MED_SLIME_EGG = ITEMS.register("med_slime_spawn_egg",
            () -> new DeferredSpawnEggItem(MED_SLIME, 0x6ACC81, 0xA83A2F, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> MEAT_SLIME_EGG =ITEMS.register("meat_slime_spawn_egg",
            () -> new DeferredSpawnEggItem(MEAT_SLIME, 0xE2606F, 0x962A3C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> MERCURIAL_SLIME_EGG = ITEMS.register("mercurial_slime_spawn_egg",
            () -> new DeferredSpawnEggItem(MERCURIAL_SLIME, 0xC8CEDA, 0x788096, new Item.Properties()));

    private THPlanarBlocks() {
    }

    private static <B extends Block> DeferredBlock<B> block(String name, Supplier<B> supplier) {
        DeferredBlock<B> b = BLOCKS.register(name, supplier);
        BLOCK_ITEMS.put(name, ITEMS.registerSimpleBlockItem(name, b, new Item.Properties()));
        return b;
    }

    private static BlockBehaviour.Properties spikeProperties(MapColor colour, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(3.0F, 3.0F).sound(sound).noOcclusion().requiresCorrectToolForDrops();
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        CloudControllers.ATTACHMENTS.register(modBus);
        modBus.addListener(THPlanarBlocks::attributes);
        modBus.addListener(THPlanarBlocks::tab);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(MEAT_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(MERCURIAL_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(VOLT_SLIME.get(), Monster.createMonsterAttributes().build());
        event.put(MED_SLIME.get(), Monster.createMonsterAttributes().build());
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            BLOCK_ITEMS.values().forEach(i -> event.accept(i.get()));
            event.accept(UNIDENTIFIABLE_MEAT.get());
            event.accept(UNIDENTIFIABLE_COOKED_MEAT.get());
            event.accept(MEAT_NUGGET.get());
            event.accept(MEAT_SLIME_EGG.get());
            event.accept(MERCURIAL_SLIME_EGG.get());
            event.accept(VOLT_SLIME_EGG.get());
            event.accept(MED_SLIME_EGG.get());
        }
    }
}
