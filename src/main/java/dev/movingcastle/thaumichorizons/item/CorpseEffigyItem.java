package dev.movingcastle.thaumichorizons.item;

import net.minecraft.world.item.Item;

/**
 * Corpse Effigy (original {@code ItemCorpseEffigy}): an adult human body built from undead remains. A pure ingredient: the vat revives
 * it (vat mode 3, later) and Concilium's Protobody recipe starts from it. Drawn as a standing figure by the item renderer.
 */
public final class CorpseEffigyItem extends Item {
    public CorpseEffigyItem(Properties properties) {
        super(properties.stacksTo(1));
    }
}
