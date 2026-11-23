package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A creature infusion (original {@code CreatureInfusionRecipe}, the {@code critterRecipes} table): the pedestal items must be
 * exactly {@code components} (as a multiset), the vat demands {@code aspects}, and on success the creature gains the mob trait
 * {@code trait}. {@code instability} is the original's number, added to the symmetry score. JSON:
 * {@code {"type": "thaumichorizons:creature_infusion", "trait": id, "components": [ingredient], "aspects": [{"aspect",
 * "amount"}], "instability": n, "research"?: {"entry", "stage"?}}}. Never crafted in a grid: it is only read by the vat.
 */
public record CreatureInfusionRecipe(ResourceLocation trait, List<Ingredient> components, List<AspectAmount> aspects, int instability,
                                     Optional<ResearchGate> research, Optional<Species> species) implements Recipe<RecipeInput>, RitualRecipe {

    /** The trait id a species recipe carries (no such trait is registered; the vat ignores it). */
    public static final ResourceLocation NO_TRAIT = ResourceLocation.fromNamespaceAndPath("thaumichorizons", "species");

    /**
     * H3: a species recipe replaces the occupant by another entity type. {@code input} is the one entity type it applies to
     * (the original's "only on the base class": an output mob is another type, so it cannot be infused again); {@code output}
     * the type that takes its place. JSON: {@code "species": {"input": "minecraft:cow", "output": "thaumichorizons:chocolate_cow"}}
     * and no {@code trait}.
     */
    public record Species(ResourceLocation input, ResourceLocation output) {
        public static final Codec<Species> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("input").forGetter(Species::input),
                ResourceLocation.CODEC.fieldOf("output").forGetter(Species::output)).apply(i, Species::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Species> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Species::input, ResourceLocation.STREAM_CODEC, Species::output, Species::new);
    }

    /** A trait recipe (the ten general infusions). */
    public CreatureInfusionRecipe(ResourceLocation trait, List<Ingredient> components, List<AspectAmount> aspects, int instability,
                                  Optional<ResearchGate> research) {
        this(trait, components, aspects, instability, research, Optional.empty());
    }

    public record AspectAmount(ResourceLocation aspect, int amount) {
        public static final Codec<AspectAmount> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("aspect").forGetter(AspectAmount::aspect),
                Codec.INT.fieldOf("amount").forGetter(AspectAmount::amount)).apply(i, AspectAmount::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, AspectAmount> STREAM_CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, AspectAmount::aspect, ByteBufCodecs.VAR_INT, AspectAmount::amount, AspectAmount::new);
    }

    public static final MapCodec<CreatureInfusionRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.optionalFieldOf("trait", NO_TRAIT).forGetter(CreatureInfusionRecipe::trait),
            Ingredient.CODEC_NONEMPTY.listOf().fieldOf("components").forGetter(CreatureInfusionRecipe::components),
            AspectAmount.CODEC.listOf().fieldOf("aspects").forGetter(CreatureInfusionRecipe::aspects),
            Codec.INT.fieldOf("instability").forGetter(CreatureInfusionRecipe::instability),
            ResearchGate.CODEC.optionalFieldOf("requires").forGetter(CreatureInfusionRecipe::research),
            Species.CODEC.optionalFieldOf("species").forGetter(CreatureInfusionRecipe::species)).apply(i, CreatureInfusionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CreatureInfusionRecipe> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, CreatureInfusionRecipe::trait,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), CreatureInfusionRecipe::components,
            AspectAmount.STREAM_CODEC.apply(ByteBufCodecs.list()), CreatureInfusionRecipe::aspects,
            ByteBufCodecs.VAR_INT, CreatureInfusionRecipe::instability,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), CreatureInfusionRecipe::research,
            ByteBufCodecs.optional(Species.STREAM_CODEC), CreatureInfusionRecipe::species,
            CreatureInfusionRecipe::new);

    /** The aspects as keys, in the recipe's order. */
    @Override
    public Map<ResourceKey<IAspect>, Integer> aspectMap() {
        Map<ResourceKey<IAspect>, Integer> m = new LinkedHashMap<>();
        for (AspectAmount a : aspects) {
            m.merge(ResourceKey.create(IAspect.REGISTRY_KEY, a.aspect()), a.amount(), Integer::sum);
        }
        return m;
    }

    /** Whether {@code items} are exactly the components, in any order (the original's multiset match, no extras). */
    @Override
    public boolean matchesItems(List<ItemStack> items) {
        return RitualRecipe.multiset(components, items);
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return THInfusion.CREATURE_INFUSION.get();
    }

    @Override
    public RecipeType<?> getType() {
        return THInfusion.CREATURE_INFUSION_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<CreatureInfusionRecipe> {
        @Override
        public MapCodec<CreatureInfusionRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, CreatureInfusionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
