package dev.movingcastle.thaumichorizons.species;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * The vis trickle of the Familiar and the Lunar Wolf: each player within 5 blocks who holds a wand gets +1 centivis (a hundredth
 * of a vis) of every primal that still has room, once per call. The original had no owner or taming check, worked in any
 * dimension, and stacked additively with every creature nearby (each runs its own loop, no cap).
 *
 * <p>The original also filled a worn Amulet of Vis Storage; Thaumaturge's amulet stores no vis (it recharges wands from the aura), so
 * only held wands are charged here.
 */
public final class WandCharging {
    public static final double RANGE = 5.0;

    private WandCharging() {
    }

    /** One pulse from {@code source}; returns how many wands it touched. */
    public static int pulse(Entity source) {
        int touched = 0;
        for (Player player : source.level().getEntitiesOfClass(Player.class, source.getBoundingBox().inflate(RANGE))) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if (!(stack.getItem() instanceof ItemWand)) {
                    continue;
                }
                boolean any = false;
                for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
                    if (WandVisHelper.addRealVis(stack, primal, 1, true) == 0) {
                        any = true;
                    }
                }
                if (any) {
                    touched++;
                }
            }
        }
        return touched;
    }
}
