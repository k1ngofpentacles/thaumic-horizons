package dev.movingcastle.thaumichorizons.species;

import dev.movingcastle.thaumichorizons.registry.THSpecies;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntityChocolateCow}: a cow whose empty-bucket milking gives a Chocolate Milk Bucket. Everything else is
 * vanilla and it breeds a plain cow. Deviation (bug fix): a calf cannot be milked, as for a vanilla cow (the original skipped
 * the baby check), and creative players keep their bucket.
 */
public class ChocolateCow extends Cow {
    public ChocolateCow(EntityType<? extends Cow> type, Level level) {
        super(type, level);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.BUCKET) && !isBaby()) {
            player.playSound(SoundEvents.COW_MILK, 1.0F, 1.0F);
            ItemStack filled = ItemUtils.createFilledResult(held, player, THSpecies.CHOCOLATE_BUCKET.get().getDefaultInstance());
            player.setItemInHand(hand, filled);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }
}
