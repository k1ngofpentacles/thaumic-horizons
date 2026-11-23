package dev.movingcastle.thaumichorizons.tools;

import dev.movingcastle.thaumichorizons.registry.THTools;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

/**
 * The finished Blast Phial (original {@code ItemSyringeInjection} meta 1, made by the Seroconverter from a {@code blast_phial_blood}).
 * Right-click throws it ({@link ThrownBlastPhial}: it splashes like a vanilla splash potion with the stack's potion contents); the
 * Injector fires it too. Original hand throw: power 0.5, so speed 0.75, sound "random.bow" at volume 0.5.
 */
public class BlastPhialItem extends Item implements ProjectileItem {
    /** Original: hand throw power 0.5 x 1.5. */
    public static final float THROW_SPEED = 0.75F;

    public BlastPhialItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            ThrownBlastPhial phial = new ThrownBlastPhial(level, player);
            phial.setItem(stack.copyWithCount(1));
            phial.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, THROW_SPEED, 1.0F);
            level.addFreshEntity(phial);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.5F,
                0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        ThrownBlastPhial phial = new ThrownBlastPhial(THTools.THROWN_BLAST_PHIAL.get(), level);
        phial.setPos(pos.x(), pos.y(), pos.z());
        phial.setItem(stack.copyWithCount(1));
        return phial;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents != null) {
            contents.addPotionTooltip(tooltip::add, 1.0F, context.tickRate());
        }
    }
}
