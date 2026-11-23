package dev.movingcastle.thaumichorizons.lens;

import dev.movingcastle.thaumichorizons.registry.THLens;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The Lens Case's contents: 18 slots in the item component {@code thaumichorizons:lens_case} (only that component is written). */
public final class LensCases {
    public static final int SLOTS = 18;

    private LensCases() {
    }

    public static NonNullList<ItemStack> read(ItemStack lensCase) {
        NonNullList<ItemStack> out = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemContainerContents contents = lensCase.get(THLens.CASE_CONTENTS.get());
        if (contents != null) {
            contents.copyInto(out);
        }
        return out;
    }

    public static void write(ItemStack lensCase, List<ItemStack> slots) {
        lensCase.set(THLens.CASE_CONTENTS.get(), ItemContainerContents.fromItems(slots));
    }
}
