package dev.movingcastle.thaumichorizons.item;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

/**
 * The Alchemical Injection (original {@code ItemSyringeInjection}, meta 0): only the Seroconverter makes it. The effects are
 * vanilla {@link PotionContents} custom effects with a custom colour, so the tooltip and tint come for free. Right-click and hold
 * (8 ticks) injects the user; striking a creature injects it. Single use, the stack is consumed either way.
 */
public class InjectionItem extends Item {
    public static final int USE_TICKS = 8;

    public InjectionItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return net.minecraft.world.item.ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!level.isClientSide()) {
            inject(stack, user, user);
        }
        if (user instanceof Player player && player.hasInfiniteMaterials()) {
            return stack;
        }
        stack.consume(1, user);
        return stack;
    }

    /** Original {@code hitEntity}: striking a creature injects it and uses the syringe up. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide()) {
            inject(stack, target, attacker);
            if (!(attacker instanceof Player player && player.hasInfiniteMaterials())) {
                stack.shrink(1);
            }
        }
        return true;
    }

    /** Adds every effect of the stack to the target; instant effects apply at once (as drinking a vanilla potion does). */
    public static void inject(ItemStack stack, LivingEntity target, Entity source) {
        for (MobEffectInstance effect : SyringeUtil.effects(stack)) {
            if (effect.getEffect().value().isInstantenous()) {
                effect.getEffect().value().applyInstantenousEffect(source, source, target, effect.getAmplifier(), 1.0);
            } else {
                target.addEffect(new MobEffectInstance(effect));
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        if (contents != null) {
            contents.addPotionTooltip(tooltip::add, 1.0F, context.tickRate());
        }
    }
}
