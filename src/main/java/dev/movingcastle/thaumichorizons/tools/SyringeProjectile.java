package dev.movingcastle.thaumichorizons.tools;

import dev.movingcastle.thaumichorizons.item.InjectionItem;
import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THTools;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/**
 * The thrown syringe (original {@code EntitySyringe}, a copied arrow). Base damage 1.5; a hit that lands applies the injection's
 * effects to the target and is used up; a miss sticks in the ground and can be picked up again (survival players; creative only for
 * creative shooters, as the original's {@code pickup} 2). Power, Punch and Flame come from the injector it was fired from (vanilla
 * data-driven enchantments through the arrow's weapon stack).
 */
public class SyringeProjectile extends AbstractArrow implements ItemSupplier {
    /** Original base damage. */
    public static final double BASE_DAMAGE = 1.5;

    public SyringeProjectile(EntityType<? extends SyringeProjectile> type, Level level) {
        super(type, level);
        this.setBaseDamage(BASE_DAMAGE);
    }

    /** Fired by a shooter; {@code weapon} is the injector (null for none), whose enchantments apply. */
    public SyringeProjectile(Level level, LivingEntity owner, ItemStack syringe, @Nullable ItemStack weapon) {
        super(THTools.SYRINGE.get(), owner, level, syringe.copyWithCount(1), weapon);
        this.setBaseDamage(BASE_DAMAGE);
        this.pickup = owner instanceof Player player && player.getAbilities().instabuild ? Pickup.CREATIVE_ONLY : Pickup.ALLOWED;
    }

    /** Dispensed or placed by hand: no owner. */
    public SyringeProjectile(Level level, double x, double y, double z, ItemStack syringe) {
        super(THTools.SYRINGE.get(), x, y, z, level, syringe.copyWithCount(1), null);
        this.setBaseDamage(BASE_DAMAGE);
        this.pickup = Pickup.ALLOWED;
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(THItems.INJECTION.get());
    }

    /** Called by the arrow only when the hit landed (and never for the Enderman's dodge): inject the target. */
    @Override
    protected void doPostHurtEffects(LivingEntity target) {
        super.doPostHurtEffects(target);
        Entity source = this.getOwner() != null ? this.getOwner() : this;
        InjectionItem.inject(this.getPickupItemStackOrigin(), target, source);
    }

    @Override
    public ItemStack getItem() {
        return this.getPickupItemStackOrigin();
    }

    /** Original dispenser behaviour: one syringe flies out of the facing side at speed 1.1 (a slight lift), inaccuracy 6. */
    public static class Dispense extends DefaultDispenseItemBehavior {
        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            Level level = source.level();
            Direction face = source.state().getValue(DispenserBlock.FACING);
            Position pos = DispenserBlock.getDispensePosition(source);
            SyringeProjectile syringe = new SyringeProjectile(level, pos.x(), pos.y(), pos.z(), stack);
            syringe.shoot(face.getStepX(), face.getStepY() + 0.1F, face.getStepZ(), 1.1F, 6.0F);
            level.addFreshEntity(syringe);
            stack.shrink(1);
            return stack;
        }

        @Override
        protected void playSound(BlockSource source) {
            source.level().levelEvent(1002, source.pos(), 0);
        }
    }
}
