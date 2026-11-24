package dev.movingcastle.thaumichorizons.planar.craft;

import dev.movingcastle.thaumichorizons.registry.THCraft;
import dev.movingcastle.thaumichorizons.registry.THRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Void Putty repair (original {@code RecipeVoidPuttyRepair}): in the crafting grid exactly one damaged damageable item, any enchantment,
 * and at least one Void Putty, nothing else. The result is a copy with damage 0 and every component kept; all the putty is used up.
 */
public final class PuttyRepairRecipe extends CustomRecipe {
    public PuttyRepairRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Pure matcher over the grid: the one damaged item and the putty count, or null when the grid is not a repair. */
    public static ItemStack damagedItem(CraftingInput input) {
        ItemStack item = ItemStack.EMPTY;
        int putty = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.isEmpty()) {
                continue;
            }
            if (s.is(THCraft.VOID_PUTTY.get())) {
                putty += s.getCount();
            } else if (item.isEmpty() && s.isDamageableItem() && s.isDamaged()) {
                item = s;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return putty > 0 ? item : ItemStack.EMPTY;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !damagedItem(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack item = damagedItem(input);
        if (item.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = item.copy();
        out.setCount(1);
        out.set(DataComponents.DAMAGE, 0);
        return out;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return THRecipes.PUTTY_REPAIR.get();
    }
}
