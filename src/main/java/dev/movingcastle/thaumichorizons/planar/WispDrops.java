package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.content.entity.WispEntity;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumichorizons.item.WispEssenceItem;
import java.util.Iterator;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/**
 * Thaumaturge's wisp drops an essentia crystal of its aspect (its stand-in for Thaumcraft 4's wisp essence, hard-coded in
 * {@code WispEntity.dropCustomDeathLoot}, so not a loot-table matter). With Horizons loaded the wisp drops wisp essence of its aspect
 * instead, as TC4 did: one item, always. The host's crystal for that death is taken out of the drops.
 */
public final class WispDrops {
    private WispDrops() {
    }

    public static void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof WispEntity wisp) || wisp.level().isClientSide() || wisp.aspect() == null) {
            return;
        }
        Iterator<ItemEntity> it = event.getDrops().iterator();
        while (it.hasNext()) {
            ItemStack stack = it.next().getItem();
            AspectInstance crystal = stack.is(TTItems.ESSENTIA_CRYSTAL.get()) ? stack.get(TTDataComponents.CRYSTAL_ASPECT.get()) : null;
            if (crystal != null && crystal.aspect().equals(wisp.aspect())) {
                it.remove();
                break;
            }
        }
        event.getDrops().add(new ItemEntity(wisp.level(), wisp.getX(), wisp.getY() + 0.1, wisp.getZ(), WispEssenceItem.of(wisp.aspect(), 1)));
    }
}
