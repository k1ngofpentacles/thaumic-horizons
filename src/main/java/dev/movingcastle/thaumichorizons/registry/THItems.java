package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.item.BloodSampleItem;
import dev.movingcastle.thaumichorizons.item.IncubatedEggItem;
import dev.movingcastle.thaumichorizons.item.InjectionItem;
import dev.movingcastle.thaumichorizons.item.WardedSyringeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);

    /** Original itemSuicidePill (H8, user S2 a): creative tab only, no recipe or research. */
    public static final DeferredItem<Item> SUICIDE_INJECTION = ITEMS.register("suicide_injection",
            () -> new dev.movingcastle.thaumichorizons.item.SuicideInjectionItem(new Item.Properties()));

    // --- H1 cycle 1
    public static final DeferredItem<Item> NUTRIENTS = ITEMS.register("nutrients", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> EGG_INCUBATED = ITEMS.register("egg_incubated", () -> new IncubatedEggItem(new Item.Properties()));

    // --- H1 cycle 2: Blood Alchemy
    public static final DeferredItem<Item> WARDED_SYRINGE = ITEMS.register("warded_syringe", () -> new WardedSyringeItem(new Item.Properties()));
    /** The player's own blood (original "human syringe", meta 0). No use action; an ingredient and the Seroconverter's input. */
    public static final DeferredItem<Item> BLOOD_SYRINGE = ITEMS.register("blood_syringe", () -> new Item(new Item.Properties()));
    /** Carries {@link THDataComponents#CRITTER}. Not in the creative tab (as the original). */
    public static final DeferredItem<Item> BLOOD_SAMPLE = ITEMS.register("blood_sample", () -> new BloodSampleItem(new Item.Properties().stacksTo(16)));
    /** Made only by the Seroconverter; holds vanilla potion contents. Not in the creative tab (as the original). */
    public static final DeferredItem<Item> INJECTION = ITEMS.register("injection", () -> new InjectionItem(new Item.Properties()));
    public static final DeferredItem<BlockItem> SEROCONVERTER = ITEMS.registerSimpleBlockItem("seroconverter", THBlocks.SEROCONVERTER, new Item.Properties());

    // --- H1 cycle 5: critter jar. Item id = the original's registry name `soulJar` (Concilium looks it up). Made by the Containment focus;
    // H2 soul jars (th_soul) reuse it. Not in the creative tab (a jar without data shows nothing).
    public static final DeferredItem<BlockItem> SOUL_JAR = ITEMS.register("soul_jar",
            () -> new dev.movingcastle.thaumichorizons.jar.SoulJarItem(THBlocks.SOUL_JAR.get(), new Item.Properties()));

    // --- H2: souls
    public static final DeferredItem<BlockItem> SOUL_SIEVE = ITEMS.registerSimpleBlockItem("soul_sieve", THBlocks.SOUL_SIEVE, new Item.Properties());
    public static final DeferredItem<BlockItem> INSPIRATRON = ITEMS.registerSimpleBlockItem("inspiratron", THBlocks.INSPIRATRON, new Item.Properties());
    public static final DeferredItem<BlockItem> SOULFORGE = ITEMS.registerSimpleBlockItem("soulforge", THBlocks.SOULFORGE, new Item.Properties());
    public static final DeferredItem<BlockItem> SOUL_BEACON = ITEMS.registerSimpleBlockItem("soul_beacon", THBlocks.SOUL_BEACON, new Item.Properties());
    /** Original: Thaumcraft's Knowledge Fragment, written by the Inspiratron. */
    public static final DeferredItem<Item> KNOWLEDGE_FRAGMENT = ITEMS.register("knowledge_fragment",
            () -> new dev.movingcastle.thaumichorizons.item.KnowledgeFragmentItem(new Item.Properties()));
    public static final DeferredItem<Item> CORPSE_EFFIGY = ITEMS.register("corpse_effigy",
            () -> new dev.movingcastle.thaumichorizons.item.CorpseEffigyItem(new Item.Properties()));
    public static final DeferredItem<Item> MIRRORED_AMULET = ITEMS.register("mirrored_amulet",
            () -> new dev.movingcastle.thaumichorizons.item.MirroredAmuletItem(new Item.Properties()));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> LOST_SOUL_SPAWN_EGG = ITEMS.register("lost_soul_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(THEntities.LOST_SOUL, 0xFFFFFF, 0xA500FF, new Item.Properties()));

    private THItems() {
    }
}
