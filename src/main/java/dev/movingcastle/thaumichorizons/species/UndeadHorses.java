package dev.movingcastle.thaumichorizons.species;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.SkeletonHorse;
import net.minecraft.world.entity.animal.horse.ZombieHorse;

/**
 * The Zombie Horse and Skeletal Horse infusions. The outputs are the vanilla undead horse types (as the original used the vanilla
 * zombie and skeleton horse kinds); what the infusion adds is the original's stat bonus: a zombie horse is sturdier (+20 maximum
 * health), a skeletal horse swifter (+0.1 movement speed).
 *
 * <p>Bug fix: the original set these in a constructor and the saved-data rebuild erased them, so the infusions changed only the
 * skin. Here they are permanent attribute modifiers, which are saved with the creature and so survive.
 */
public final class UndeadHorses {
    public static final ResourceLocation ZOMBIE_HEALTH = ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "zombie_horse_health");
    public static final ResourceLocation SKELETON_SPEED = ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "skeletal_horse_speed");

    private UndeadHorses() {
    }

    /** Adds the bonus when {@code horse} is a vanilla zombie or skeleton horse; safe to call twice. */
    public static void applyBonus(LivingEntity horse) {
        if (horse instanceof ZombieHorse) {
            add(horse.getAttribute(Attributes.MAX_HEALTH), new AttributeModifier(ZOMBIE_HEALTH, 20.0, AttributeModifier.Operation.ADD_VALUE));
        } else if (horse instanceof SkeletonHorse) {
            add(horse.getAttribute(Attributes.MOVEMENT_SPEED), new AttributeModifier(SKELETON_SPEED, 0.1, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void add(AttributeInstance instance, AttributeModifier modifier) {
        if (instance != null && !instance.hasModifier(modifier.id())) {
            instance.addPermanentModifier(modifier);
        }
    }
}
