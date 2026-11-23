package dev.movingcastle.thaumichorizons.tools;

import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THTools;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The injector's drum: seven chambers kept in the item component {@code thaumichorizons:injector_ammo} (an
 * {@link ItemContainerContents}; empty chambers allowed). The component is the only thing the injector's GUI writes, so the stack's
 * other components (enchantments, damage, name) survive opening and closing it (the original rebuilt the whole NBT and lost them).
 */
public final class InjectorAmmo {
    public static final int SLOTS = 7;

    private InjectorAmmo() {
    }

    /** What the drum may hold: the two injection items (original: either meta of the injection item). */
    public static boolean isAmmo(ItemStack stack) {
        return stack.is(THItems.INJECTION.get()) || stack.is(THTools.BLAST_PHIAL.get());
    }

    /** The seven chambers; chamber 0 is the one that fires. */
    public static NonNullList<ItemStack> read(ItemStack injector) {
        NonNullList<ItemStack> out = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemContainerContents contents = injector.get(THTools.INJECTOR_AMMO.get());
        if (contents != null) {
            contents.copyInto(out);
        }
        return out;
    }

    public static void write(ItemStack injector, List<ItemStack> chambers) {
        injector.set(THTools.INJECTOR_AMMO.get(), ItemContainerContents.fromItems(chambers));
    }

    /** Original {@code rotateAmmo}: chamber 0 is dropped and 1..6 move down; chamber 6 is empty. */
    public static void rotate(NonNullList<ItemStack> chambers) {
        for (int i = 0; i < SLOTS - 1; i++) {
            chambers.set(i, chambers.get(i + 1));
        }
        chambers.set(SLOTS - 1, ItemStack.EMPTY);
    }
}
