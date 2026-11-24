package dev.movingcastle.thaumichorizons.planar.craft;

import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.VoidCraft;
import dev.movingcastle.thaumichorizons.registry.THCraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Void metal ingots dropped into a stable rift become that many Void Putty, stored on the rift and taken out with a wand click. */
public final class PuttyCraft implements VoidCraft.Handler {
    public static final PuttyCraft INSTANCE = new PuttyCraft();

    private PuttyCraft() {
    }

    @Override
    public boolean claims(ItemStack stack) {
        return stack.is(TTItems.INGOT_VOID.get());
    }

    @Override
    public void handle(ServerLevel level, RiftBlockEntity rift, ItemEntity item) {
        rift.store(new ItemStack(THCraft.VOID_PUTTY.get(), item.getItem().getCount()));
        item.discard();
    }
}
