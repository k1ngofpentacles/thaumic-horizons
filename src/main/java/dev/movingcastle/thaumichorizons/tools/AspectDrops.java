package dev.movingcastle.thaumichorizons.tools;

import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.content.taint.item.EssentiaCrystalFactory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Shared by Alchemite and the Disintegration focus: the aspects of a block (the aspect index of its item) and the crystals that come
 * out of it, one stack per aspect with one crystal per point of the aspect (original {@code itemCrystalEssence}, stack size = amount).
 * The crystals are invulnerable item entities spawned at the block's centre (the original spawned them at the block's corner).
 */
public final class AspectDrops {
    private AspectDrops() {
    }

    /** The aspects of the block's item; empty when the block has no item or the index knows nothing of it. */
    public static AspectList aspectsOf(BlockState state) {
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) {
            return AspectList.EMPTY;
        }
        return AspectIndexAccess.of(new ItemStack(item));
    }

    /** Spawns {@code multiplier} crystals per aspect point at {@code at}, split into stacks of the crystal's maximum size. Returns the number of crystals. */
    public static int spawn(ServerLevel level, Vec3 at, AspectList aspects, int multiplier) {
        int total = 0;
        for (AspectInstance entry : aspects.entries()) {
            int left = entry.amount() * Math.max(1, multiplier);
            while (left > 0) {
                ItemStack stack = EssentiaCrystalFactory.of(entry.aspect(), 1);
                int n = Math.min(left, stack.getMaxStackSize());
                stack.setCount(n);
                ItemEntity drop = new ItemEntity(level, at.x, at.y, at.z, stack);
                drop.setInvulnerable(true);
                drop.setDefaultPickUpDelay();
                level.addFreshEntity(drop);
                left -= n;
                total += n;
            }
        }
        return total;
    }
}
