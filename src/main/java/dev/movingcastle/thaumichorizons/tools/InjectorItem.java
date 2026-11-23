package dev.movingcastle.thaumichorizons.tools;

import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THTools;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * The Injector (original {@code ItemInjector}): a ranged weapon with a rotating drum of seven chambers. Sneak + right-click opens the
 * drum ({@link InjectorMenu}); right-click with an empty first chamber turns the drum; otherwise hold to draw and release to fire the
 * first chamber's injection (a {@link SyringeProjectile}) or blast phial ({@link ThrownBlastPhial}). The draw curve is the original's:
 * {@code f = t/30; f = (f*f + 2f)/3}, nothing below 0.1, full at 1.0 (a critical hit for syringes). Enchantments Power, Punch, Flame
 * and Unbreaking work (vanilla, through the enchantable tags); Infinity is accepted and does nothing, as the research says.
 */
public class InjectorItem extends Item {
    /** Original use duration. */
    public static final int USE_TICKS = 72000;
    /** Ticks for a full draw. */
    public static final float FULL_DRAW = 30.0F;
    /** Original projectile speed multiplier (f x 2 handed to a 1.5x launcher) mapped to 1.21 launch speed. */
    public static final float SPEED = 3.0F;

    public InjectorItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** The original curve: draw fraction after {@code ticks} ticks, clamped to 1. */
    public static float draw(int ticks) {
        float f = ticks / FULL_DRAW;
        f = (f * f + 2.0F * f) / 3.0F;
        return Math.min(f, 1.0F);
    }

    @Override
    public int getEnchantmentValue() {
        return 3;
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
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer server) {
                server.openMenu(new SimpleMenuProvider((id, inventory, p) -> new InjectorMenu(id, inventory, hand), Component.translatable("item.thaumichorizons.injector")),
                        buf -> buf.writeVarInt(hand.ordinal()));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        NonNullList<ItemStack> chambers = InjectorAmmo.read(stack);
        if (chambers.get(0).isEmpty()) {
            // empty chamber: turn the drum to the next one (original: the first click only clicks, so an untouched injector just clicks)
            if (!level.isClientSide()) {
                InjectorAmmo.rotate(chambers);
                InjectorAmmo.write(stack, chambers);
            }
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) {
            return;
        }
        float f = draw(this.getUseDuration(stack, entity) - timeLeft);
        if (f < 0.1F) {
            return;
        }
        NonNullList<ItemStack> chambers = InjectorAmmo.read(stack);
        ItemStack ammo = chambers.get(0);
        if (ammo.isEmpty()) {
            return;
        }
        if (!level.isClientSide()) {
            fire(level, player, stack, ammo, f);
            InjectorAmmo.rotate(chambers);
            InjectorAmmo.write(stack, chambers);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F,
                1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + f * 0.5F);
    }

    /** Launches one chamber's worth: an injection becomes a syringe, a blast phial a thrown phial. {@code f} is the draw fraction. */
    public static void fire(Level level, Player player, ItemStack injector, ItemStack ammo, float f) {
        if (ammo.is(THItems.INJECTION.get())) {
            SyringeProjectile syringe = new SyringeProjectile(level, player, ammo, injector);
            syringe.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, f * SPEED, 1.0F);
            if (f >= 1.0F) {
                syringe.setCritArrow(true);
            }
            level.addFreshEntity(syringe);
        } else if (ammo.is(THTools.BLAST_PHIAL.get())) {
            ThrownBlastPhial phial = new ThrownBlastPhial(level, player);
            phial.setItem(ammo.copyWithCount(1));
            phial.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, f * SPEED, 1.0F);
            level.addFreshEntity(phial);
        }
    }
}
