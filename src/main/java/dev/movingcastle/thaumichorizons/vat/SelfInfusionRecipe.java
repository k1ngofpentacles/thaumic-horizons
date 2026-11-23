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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A self-infusion (original {@code SelfInfusionRecipe}, the {@code selfRecipes} table): the ritual of a vat standing by on its
 * revived effigy. {@code infusion} is the original id 1..10 stored in the vat and in the player. JSON:
 * {@code {"type": "thaumichorizons:self_infusion", "infusion": n, "components": [ingredient], "aspects": [{"aspect", "amount"}],
 * "instability": n, "requires"?: {"entry", "stage"?}}}. Never crafted in a grid: it is only read by the vat.
 */
public record SelfInfusionRecipe(int infusion, List<Ingredient> components, List<CreatureInfusionRecipe.AspectAmount> aspects, int instability,
                                 Optional<ResearchGate> research) implements Recipe<RecipeInput>, RitualRecipe {

    public static final MapCodec<SelfInfusionRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.intRange(1, 12).fieldOf("infusion").forGetter(SelfInfusionRecipe::infusion),
            Ingredient.CODEC_NONEMPTY.listOf().fieldOf("components").forGetter(SelfInfusionRecipe::components),
            CreatureInfusionRecipe.AspectAmount.CODEC.listOf().fieldOf("aspects").forGetter(SelfInfusionRecipe::aspects),
            Codec.INT.fieldOf("instability").forGetter(SelfInfusionRecipe::instability),
            ResearchGate.CODEC.optionalFieldOf("requires").forGetter(SelfInfusionRecipe::research)).apply(i, SelfInfusionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SelfInfusionRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SelfInfusionRecipe::infusion,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), SelfInfusionRecipe::components,
            CreatureInfusionRecipe.AspectAmount.STREAM_CODEC.apply(ByteBufCodecs.list()), SelfInfusionRecipe::aspects,
            ByteBufCodecs.VAR_INT, SelfInfusionRecipe::instability,
            ByteBufCodecs.optional(ResearchGate.STREAM_CODEC), SelfInfusionRecipe::research,
            SelfInfusionRecipe::new);

    @Override
    public Map<ResourceKey<IAspect>, Integer> aspectMap() {
        Map<ResourceKey<IAspect>, Integer> m = new LinkedHashMap<>();
        for (CreatureInfusionRecipe.AspectAmount a : aspects) {
            m.merge(ResourceKey.create(IAspect.REGISTRY_KEY, a.aspect()), a.amount(), Integer::sum);
        }
        return m;
    }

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
        return THInfusion.SELF_INFUSION.get();
    }

    @Override
    public RecipeType<?> getType() {
        return THInfusion.SELF_INFUSION_TYPE.get();
    }

    public static final class Serializer implements RecipeSerializer<SelfInfusionRecipe> {
        @Override
        public MapCodec<SelfInfusionRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SelfInfusionRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
