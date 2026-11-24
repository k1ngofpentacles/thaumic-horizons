package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.craft.PuttyRepairRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ThaumicHorizons.MODID);
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ThaumicHorizons.MODID);

    /** H7-5: one damaged item plus Void Putty gives the item whole. */
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<PuttyRepairRecipe>> PUTTY_REPAIR =
            SERIALIZERS.register("void_putty_repair", () -> new SimpleCraftingRecipeSerializer<>(PuttyRepairRecipe::new));

    private THRecipes() {
    }
}
