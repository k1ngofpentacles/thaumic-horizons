package dev.movingcastle.thaumichorizons.item;

import dev.movingcastle.thaumichorizons.registry.THItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Warded Syringe (original {@code ItemSyringeEmpty}, design J7). Right-click: a creature within reach that is a passive,
 * non-undead, non-villager mob gives a Blood Sample; a hostile, undead or villager target does nothing; air or a player gives
 * the user's own blood (a Blood Syringe). One syringe is used up when the result fits in the inventory.
 */
public class WardedSyringeItem extends Item {
    public WardedSyringeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack syringe = player.getItemInHand(hand);
        Entity target = SyringeUtil.pointedEntity(level, player, SyringeUtil.REACH);
        ItemStack result;
        if (target instanceof LivingEntity living && !(target instanceof Player)) {
            if (!SyringeUtil.sampleable(target)) {
                return InteractionResultHolder.pass(syringe);
            }
            result = level.isClientSide() ? new ItemStack(THItems.BLOOD_SAMPLE.get()) : SyringeUtil.makeSample(living, THItems.BLOOD_SAMPLE.get());
        } else {
            result = new ItemStack(THItems.BLOOD_SYRINGE.get());
        }
        if (!level.isClientSide()) {
            if (!player.getInventory().add(result)) {
                return InteractionResultHolder.fail(syringe);
            }
            syringe.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(syringe, level.isClientSide());
    }
}
