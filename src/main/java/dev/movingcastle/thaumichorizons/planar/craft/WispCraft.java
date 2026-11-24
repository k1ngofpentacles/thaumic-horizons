package dev.movingcastle.thaumichorizons.planar.craft;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.entity.WispEntity;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.VoidCraft;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** Salis Mundus dropped into a stable rift: per grain 1 to 4 wisps at the rift, each of a random aspect of the rift (the host picks one when it has none). */
public final class WispCraft implements VoidCraft.Handler {
    public static final WispCraft INSTANCE = new WispCraft();

    private WispCraft() {
    }

    @Override
    public boolean claims(ItemStack stack) {
        return stack.is(TTItems.SALIS_MUNDUS.get());
    }

    /** Pure: how many wisps one grain makes (1 to 4). */
    public static int wispsPerGrain(RandomSource random) {
        return random.nextInt(4) + 1;
    }

    /** Pure: a random aspect of the list, or null when it is empty. */
    @Nullable
    public static Holder<IAspect> pickAspect(AspectList list, RandomSource random) {
        List<AspectInstance> entries = list.entries();
        return entries.isEmpty() ? null : entries.get(random.nextInt(entries.size())).aspect();
    }

    @Override
    public void handle(ServerLevel level, RiftBlockEntity rift, ItemEntity item) {
        takeGrain(level, rift, item);
    }

    /** Wisps within this many blocks of the rift count against the cap. */
    public static final double CAP_RANGE = 32.0;

    /** Pure: whether the cap stops the rift from taking a grain. */
    public static boolean capped(int nearbyWisps, int cap) {
        return nearbyWisps >= cap;
    }

    /**
     * One scan's work on one item entity (deviation from the original, which took the whole stack at once): at most one grain, and none while
     * {@link PlaneConfig#wispCap()} or more wisps are within 32 blocks (the salt waits in the box). Returns whether a grain was taken.
     */
    public static boolean takeGrain(ServerLevel level, RiftBlockEntity rift, ItemEntity item) {
        int near = level.getEntitiesOfClass(WispEntity.class, new net.minecraft.world.phys.AABB(rift.getBlockPos()).inflate(CAP_RANGE)).size();
        if (capped(near, PlaneConfig.wispCap())) {
            return false;
        }
        ItemStack stack = item.getItem();
        if (stack.getCount() <= 1) {
            item.discard();
        } else {
            ItemStack rest = stack.copy();
            rest.shrink(1);
            item.setItem(rest);
        }
        spawn(level, rift, wispsPerGrain(level.random));
        return true;
    }

    /** Spawns {@code n} wisps at the rift; returns them. */
    public static List<WispEntity> spawn(ServerLevel level, RiftBlockEntity rift, int n) {
        BlockPos pos = rift.getBlockPos();
        List<WispEntity> out = new java.util.ArrayList<>();
        for (int i = 0; i < n; i++) {
            WispEntity wisp = TTEntities.WISP.get().create(level);
            if (wisp == null) {
                continue;
            }
            wisp.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            Holder<IAspect> aspect = pickAspect(rift.aspects(), level.random);
            if (aspect != null) {
                aspect.unwrapKey().ifPresent(k -> wisp.setAspect(k.location()));
            }
            level.addFreshEntity(wisp);
            out.add(wisp);
        }
        return out;
    }
}
