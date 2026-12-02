package dev.movingcastle.thaumichorizons.registry;

import com.mojang.serialization.Codec;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.self.SelfData;
import dev.movingcastle.thaumichorizons.vat.CreatureInfusionRecipe;
import dev.movingcastle.thaumichorizons.vat.SelfInfusionRecipe;
import dev.movingcastle.thaumichorizons.vat.InfusionData;
import dev.movingcastle.thaumichorizons.vat.VatMatrixBlock;
import dev.movingcastle.thaumichorizons.vat.VatMatrixBlockEntity;
import dev.movingcastle.thaumichorizons.vat.trait.InfusionTraits;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** H1-4: the Modified Runic Matrix, the creature infusion recipe type, the infusion attachment and the ten mob traits. */
public final class THInfusion {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ThaumicHorizons.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ThaumicHorizons.MODID);
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ThaumicHorizons.MODID);

    /** Original {@code BlockVatMatrix}: invisible block, drawn by its renderer. */
    public static final DeferredBlock<VatMatrixBlock> VAT_MATRIX = BLOCKS.registerBlock("vat_matrix", VatMatrixBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(2.0F, 10.0F).sound(SoundType.METAL).noOcclusion().lightLevel(s -> 6));
    public static final DeferredItem<BlockItem> VAT_MATRIX_ITEM = ITEMS.registerSimpleBlockItem("vat_matrix", VAT_MATRIX, new Item.Properties());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VatMatrixBlockEntity>> MATRIX_ENTITY = BLOCK_ENTITIES.register("vat_matrix",
            () -> BlockEntityType.Builder.of(VatMatrixBlockEntity::new, VAT_MATRIX.get()).build(null));

    /** The original's {@code itemDummy} meta 7: the unobtainable catalyst of the research display recipes. */
    public static final DeferredItem<Item> VAT_DUMMY = ITEMS.register("vat_dummy", () -> new Item(new Item.Properties().stacksTo(1)));
    /** The ten infusion icons (original {@code itemInfusionCheat} metas): results of the display recipes, never obtainable. */
    public static final Map<String, DeferredItem<Item>> DISPLAY = new LinkedHashMap<>();

    static {
        for (String name : InfusionTraits.NAMES) {
            DISPLAY.put(name, ITEMS.register("infusion_" + name, () -> new Item(new Item.Properties().stacksTo(1))));
        }
    }

    /** The self-infusion display icons (original {@code itemDummy} infusion names): results of the research pages, never obtainable. */
    public static final Map<String, DeferredItem<Item>> SELF_DISPLAY = new LinkedHashMap<>();

    static {
        for (String name : SelfData.NAMES) {
            SELF_DISPLAY.put(name, ITEMS.register("self_" + name, () -> new Item(new Item.Properties().stacksTo(1))));
        }
    }

    /** What a player carries of the self-infusions (H4). */
    public static final Supplier<AttachmentType<SelfData>> SELF = ATTACHMENTS.register("self",
            () -> AttachmentType.builder(() -> SelfData.EMPTY).serialize(SelfData.CODEC, d -> !d.isEmpty()).build());

    /** The Second Tenancy's soul record (H9-1): kept across death. */
    public static final Supplier<AttachmentType<dev.movingcastle.thaumichorizons.tenancy.TenancyData>> TENANCY = ATTACHMENTS.register("tenancy",
            () -> AttachmentType.builder(() -> dev.movingcastle.thaumichorizons.tenancy.TenancyData.EMPTY)
                    .serialize(dev.movingcastle.thaumichorizons.tenancy.TenancyData.CODEC, d -> !d.isEmpty()).copyOnDeath().build());

    public static final DeferredHolder<RecipeSerializer<?>, SelfInfusionRecipe.Serializer> SELF_INFUSION =
            SERIALIZERS.register("self_infusion", SelfInfusionRecipe.Serializer::new);
    public static final DeferredHolder<RecipeType<?>, RecipeType<SelfInfusionRecipe>> SELF_INFUSION_TYPE =
            TYPES.register("self_infusion", () -> RecipeType.simple(ThaumicHorizons.id("self_infusion")));

    public static final DeferredHolder<RecipeSerializer<?>, dev.movingcastle.thaumichorizons.tenancy.SigningRecipe.Serializer> SIGNING =
            SERIALIZERS.register("signing", dev.movingcastle.thaumichorizons.tenancy.SigningRecipe.Serializer::new);
    public static final DeferredHolder<RecipeType<?>, RecipeType<dev.movingcastle.thaumichorizons.tenancy.SigningRecipe>> SIGNING_TYPE =
            TYPES.register("signing", () -> RecipeType.simple(ThaumicHorizons.id("signing")));

    public static final Supplier<AttachmentType<InfusionData>> INFUSION = ATTACHMENTS.register("infusion",
            () -> AttachmentType.builder(() -> InfusionData.EMPTY).serialize(InfusionData.CODEC, d -> !d.isEmpty()).build());

    public static final DeferredHolder<RecipeSerializer<?>, CreatureInfusionRecipe.Serializer> CREATURE_INFUSION =
            SERIALIZERS.register("creature_infusion", CreatureInfusionRecipe.Serializer::new);
    public static final DeferredHolder<RecipeType<?>, RecipeType<CreatureInfusionRecipe>> CREATURE_INFUSION_TYPE =
            TYPES.register("creature_infusion", () -> RecipeType.simple(ThaumicHorizons.id("creature_infusion")));

    private THInfusion() {
    }

    /** Called once from the mod constructor. */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ATTACHMENTS.register(modBus);
        SERIALIZERS.register(modBus);
        TYPES.register(modBus);
        InfusionTraits.TRAITS.register(modBus);
        modBus.addListener(THInfusion::tabs);
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(VAT_MATRIX_ITEM.get());
        }
    }
}
