package dev.movingcastle.thaumichorizons.species;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Original {@code EntityGuardianPanther}: a human-sized cat (1.2 x 1.6 blocks, drawn twice the cat's size) that defends its owner
 * like a tamed wolf. Numbers: 24 health, speed 0.5 (a cat's is 0.3), 6 attack damage. Goals as the original: it has no tempt or
 * run-from-players goal and no sit-on-block goal, but it sits when told, follows its owner, mates and attacks on collision.
 * Any food heals it by the food's nutrition (nothing is needed to tame it).
 *
 * <p>{@link #resetStats} is the original's {@code IEntityInfusedStats} hook: the infusion rebuilds the creature from the cat's
 * saved data, so the panther's own numbers are set again afterwards.
 */
public class GuardianPanther extends InfusedCat implements InfusedStats {
    public static final double HEALTH = 24.0;
    public static final double SPEED = 0.5;
    public static final double DAMAGE = 6.0;

    public GuardianPanther(EntityType<? extends Cat> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Cat.createAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.MOVEMENT_SPEED, SPEED).add(Attributes.ATTACK_DAMAGE, DAMAGE);
    }

    @Override
    public void resetStats() {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(SPEED);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(DAMAGE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.5F));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.0, 10.0F, 5.0F));
        goalSelector.addGoal(6, new BreedGoal(this, 0.8));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 10.0F));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
    }

    /** Any food, while hurt: eat one and heal by its nutrition (the original's only interaction). */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        FoodProperties food = held.getFoodProperties(this);
        if (food != null && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                heal(food.nutrition());
                usePlayerItem(player, hand, held);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }
}
