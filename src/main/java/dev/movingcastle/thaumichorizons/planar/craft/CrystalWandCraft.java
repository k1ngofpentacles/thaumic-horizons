package dev.movingcastle.thaumichorizons.planar.craft;

import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.VoidCraft;
import dev.movingcastle.thaumichorizons.registry.THCraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * An Inert Crystal Wand dropped into a stable rift becomes a full Crystalline Wand stored on the rift (original: one wand per item
 * entity, the rest of a stack is lost; the wand stacks to one here, so each item entity makes one).
 */
public final class CrystalWandCraft implements VoidCraft.Handler {
    public static final CrystalWandCraft INSTANCE = new CrystalWandCraft();

    private CrystalWandCraft() {
    }

    @Override
    public boolean claims(ItemStack stack) {
        return stack.is(THCraft.INERT_CRYSTAL_WAND.get());
    }

    @Override
    public void handle(ServerLevel level, RiftBlockEntity rift, ItemEntity item) {
        for (int i = 0; i < item.getItem().getCount(); i++) {
            rift.store(CrystalWand.full());
        }
        item.discard();
    }
}
