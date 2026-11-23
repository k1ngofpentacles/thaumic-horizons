package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class THTags {
    /** Items the Seroconverter's input slot takes (Blood Syringe; the Blast Phial of H5 is listed optionally). */
    public static final TagKey<Item> SEROCONVERTER_INPUT = TagKey.create(Registries.ITEM, ThaumicHorizons.id("seroconverter_input"));

    private THTags() {
    }
}
