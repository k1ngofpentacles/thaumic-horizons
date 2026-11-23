package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** What the vat ritual needs of a recipe: the pedestal items, the essentia, the instability. Creature and self infusions both are one. */
public interface RitualRecipe {
    List<Ingredient> components();

    Map<ResourceKey<IAspect>, Integer> aspectMap();

    int instability();

    boolean matchesItems(List<ItemStack> items);

    /** The multiset match both recipe kinds use: every component takes one distinct item, nothing left over. */
    static boolean multiset(List<Ingredient> components, List<ItemStack> items) {
        return items.size() == components.size() && assign(components, items, new boolean[items.size()], 0);
    }

    private static boolean assign(List<Ingredient> components, List<ItemStack> items, boolean[] used, int component) {
        if (component == components.size()) {
            return true;
        }
        for (int i = 0; i < items.size(); i++) {
            if (!used[i] && components.get(component).test(items.get(i))) {
                used[i] = true;
                if (assign(components, items, used, component + 1)) {
                    return true;
                }
                used[i] = false;
            }
        }
        return false;
    }
}
