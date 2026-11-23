package dev.movingcastle.thaumichorizons.vat.trait;

import com.leclowndu93150.thaumaturge.api.entity.trait.MobTrait;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraitGoals;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraitModifiers;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.vat.InfusionData;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The ten creature infusions as Thaumaturge mob traits (original {@code EntityInfusionProperties} ids 1-10). A trait is
 * stateless; what an individual needs (owner, sitting, runic charge, costs) is in {@link InfusionData}. Effects that need to
 * cancel an event (Enderheart) or react to a click (Portability, the loyalty sit toggle) live in {@link TraitEvents}.
 */
public final class InfusionTraits {
    /** Path names, in the original's id order 1-10. */
    public static final List<String> NAMES = List.of("quicksilver_limbs", "thaumium_claws", "awakened_blood", "diamondflesh", "enderheart",
            "shockskin", "instilled_loyalty", "runic_hide", "eldritch_fangs", "portability");
    /** The original's limit per creature (the size of its infusion array). */
    public static final int MAX = 12;
    public static final DeferredRegister<MobTrait> TRAITS = DeferredRegister.create(MobTrait.REGISTRY_KEY, ThaumicHorizons.MODID);

    public static final DeferredHolder<MobTrait, Quicksilver> QUICKSILVER_LIMBS = TRAITS.register("quicksilver_limbs", Quicksilver::new);
    public static final DeferredHolder<MobTrait, Claws> THAUMIUM_CLAWS = TRAITS.register("thaumium_claws", Claws::new);
    public static final DeferredHolder<MobTrait, AwakenedBlood> AWAKENED_BLOOD = TRAITS.register("awakened_blood", AwakenedBlood::new);
    public static final DeferredHolder<MobTrait, Diamondflesh> DIAMONDFLESH = TRAITS.register("diamondflesh", Diamondflesh::new);
    public static final DeferredHolder<MobTrait, MarkerBehaviour> ENDERHEART = TRAITS.register("enderheart", MarkerBehaviour::new);
    public static final DeferredHolder<MobTrait, Shockskin> SHOCKSKIN = TRAITS.register("shockskin", Shockskin::new);
    public static final DeferredHolder<MobTrait, InstilledLoyalty> INSTILLED_LOYALTY = TRAITS.register("instilled_loyalty", InstilledLoyalty::new);
    public static final DeferredHolder<MobTrait, RunicHide> RUNIC_HIDE = TRAITS.register("runic_hide", RunicHide::new);
    public static final DeferredHolder<MobTrait, Fangs> ELDRITCH_FANGS = TRAITS.register("eldritch_fangs", Fangs::new);
    public static final DeferredHolder<MobTrait, MarkerBehaviour> PORTABILITY = TRAITS.register("portability", MarkerBehaviour::new);

    private InfusionTraits() {
    }

    /** How many of our infusions the creature carries. */
    public static int count(LivingEntity mob) {
        int n = 0;
        for (Holder<MobTrait> h : MobTraits.traits(mob)) {
            if (h.unwrapKey().map(k -> k.location().getNamespace().equals(ThaumicHorizons.MODID)).orElse(false)) {
                n++;
            }
        }
        return n;
    }

    public static boolean has(LivingEntity mob, DeferredHolder<MobTrait, ?> trait) {
        return MobTraits.has(mob, trait.getKey());
    }

    @SuppressWarnings("unchecked")
    public static ResourceKey<MobTrait> key(String name) {
        return ResourceKey.create(MobTrait.REGISTRY_KEY, ThaumicHorizons.id(name));
    }

    // ------------------------------------------------------------------ the traits

    /** Behaviour lives in {@link TraitEvents} (Enderheart cancels projectile damage, Portability reacts to the wand). */
    public static final class MarkerBehaviour implements MobTrait {
    }

    /** 1: +30% movement speed and a Jump Boost I leap (the attribute, +0.1 on 0.42). */
    public static final class Quicksilver implements MobTrait {
        @Override
        public void modifiers(LivingEntity mob, MobTraitModifiers m) {
            m.add(Attributes.MOVEMENT_SPEED, 0.3, Operation.ADD_MULTIPLIED_BASE);
            m.add(Attributes.JUMP_STRENGTH, 0.1, Operation.ADD_VALUE);
        }
    }

    /** 2: attack damage +200% of base (original operation 1, amount 2). Creatures without an attack damage attribute gain nothing. */
    public static final class Claws implements MobTrait {
        @Override
        public void modifiers(LivingEntity mob, MobTraitModifiers m) {
            m.add(Attributes.ATTACK_DAMAGE, 2.0, Operation.ADD_MULTIPLIED_BASE);
        }
    }

    /** 3: Regeneration I for ever: one health every 50 ticks while hurt. */
    public static final class AwakenedBlood implements MobTrait {
        @Override
        public void tick(LivingEntity mob) {
            if (mob.tickCount % 50 == 0 && mob.getHealth() < mob.getMaxHealth()) {
                mob.heal(1.0F);
            }
        }
    }

    /** 4: Resistance I for ever (a fifth off damage that does not bypass resistance) and a sparkle in bright light. */
    public static final class Diamondflesh implements MobTrait {
        @Override
        public float onHurt(LivingEntity mob, LivingEntity attacker, DamageSource source, float amount) {
            return source.is(DamageTypeTags.BYPASSES_RESISTANCE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? amount : amount * 0.8F;
        }

        @Override
        public void tick(LivingEntity mob) {
            if (mob.tickCount % 10 == 0 && mob.level() instanceof ServerLevel level && level.getMaxLocalRawBrightness(mob.blockPosition()) >= 12) {
                level.sendParticles(ParticleTypes.END_ROD, mob.getRandomX(0.6), mob.getRandomY(), mob.getRandomZ(0.6), 1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    /** 6: every 30 ticks, 1 magic damage and a bolt at whoever it is fighting (its target, or the last to hurt it). */
    public static final class Shockskin implements MobTrait {
        public static final int PERIOD = 30;
        public static final double RANGE = 16.0;

        @Override
        public void tick(LivingEntity mob) {
            if (mob.tickCount % PERIOD != 0 || !(mob.level() instanceof ServerLevel level)) {
                return;
            }
            LivingEntity target = mob instanceof Mob m ? m.getTarget() : null;
            if (target == null) {
                target = mob.getLastHurtByMob();
            }
            if (target == null || !target.isAlive() || target.distanceToSqr(mob) > RANGE * RANGE) {
                return;
            }
            target.hurt(mob.damageSources().indirectMagic(mob, mob), 1.0F);
            double dx = target.getX() - mob.getX();
            double dy = target.getEyeY() - mob.getEyeY();
            double dz = target.getZ() - mob.getZ();
            int steps = Mth.ceil(Math.sqrt(dx * dx + dy * dy + dz * dz) * 3.0);
            for (int i = 0; i <= steps; i++) {
                double f = i / (double) Math.max(1, steps);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, mob.getX() + dx * f + (level.random.nextDouble() - 0.5) * 0.3,
                        mob.getEyeY() + dy * f + (level.random.nextDouble() - 0.5) * 0.3, mob.getZ() + dz * f + (level.random.nextDouble() - 0.5) * 0.3,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
            level.playSound(null, mob.blockPosition(), TTSounds.ZAP.get(), SoundSource.NEUTRAL, 0.5F, 1.0F);
        }
    }

    /** 7: the creature's own AI is replaced by follow, sit and defend goals for its owner (original {@code applyNewAI}). */
    public static final class InstilledLoyalty implements MobTrait {
        @Override
        public boolean replacesNativeAi(LivingEntity mob) {
            return true;
        }

        @Override
        public void goals(PathfinderMob mob, MobTraitGoals g) {
            g.add(1, new FloatGoal(mob));
            g.add(2, new LoyaltyGoals.SitGoal(mob));
            g.add(3, new LeapAtTargetGoal(mob, 0.4F));
            g.add(4, new LoyaltyGoals.AttackGoal(mob));
            g.add(5, new LoyaltyGoals.FollowOwnerGoal(mob, 1.0, 10.0F, 2.0F));
            if (mob instanceof Animal animal) {
                g.add(6, new BreedGoal(animal, 1.0));
            }
            g.add(7, new WaterAvoidingRandomStrollGoal(mob, 1.0));
            g.add(9, new LookAtPlayerGoal(mob, Player.class, 8.0F));
            g.add(9, new RandomLookAroundGoal(mob));
            g.addTarget(1, new LoyaltyGoals.OwnerHurtByTargetGoal(mob));
            g.addTarget(2, new LoyaltyGoals.OwnerHurtTargetGoal(mob));
            g.addTarget(3, new HurtByTargetGoal(mob).setAlertOthers());
        }
    }

    /** 8: a runic shield of 6 that refills one point per 100 ticks and absorbs damage (not drowning, withering, the void, starving). */
    public static final class RunicHide implements MobTrait {
        public static final int CHARGE = 6;
        public static final int REFILL = 100;

        @Override
        public void onAdded(LivingEntity mob) {
            InfusionData d = InfusionData.of(mob);
            if (d.runic() < 0) {
                InfusionData.set(mob, d.withRunic(CHARGE));
            }
        }

        @Override
        public void tick(LivingEntity mob) {
            InfusionData d = InfusionData.of(mob);
            if (d.runic() < 0) {
                InfusionData.set(mob, d.withRunic(CHARGE));
            } else if (mob.tickCount % REFILL == 0 && d.runic() < CHARGE) {
                InfusionData.set(mob, d.withRunic(d.runic() + 1));
            }
        }

        @Override
        public float onHurt(LivingEntity mob, LivingEntity attacker, DamageSource source, float amount) {
            if (source.is(DamageTypes.DROWN) || source.is(DamageTypes.WITHER) || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                    || source.is(DamageTypes.STARVE)) {
                return amount;
            }
            InfusionData d = InfusionData.of(mob);
            int charge = d.runic() < 0 ? CHARGE : d.runic();
            if (charge <= 0 || amount <= 0.0F) {
                return amount;
            }
            float left;
            if (charge > amount) {
                charge -= (int) amount;
                left = 0.0F;
            } else {
                left = amount - charge;
                charge = 0;
            }
            InfusionData.set(mob, d.withRunic(charge));
            if (mob.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.ENCHANT, mob.getX(), mob.getY() + mob.getBbHeight() * 0.5, mob.getZ(), 12, 0.4, 0.4, 0.4, 0.5);
                level.playSound(null, mob.blockPosition(), TTSounds.RUNICSHIELDEFFECT.get(), SoundSource.NEUTRAL, 0.5F, 1.0F);
            }
            return left;
        }
    }

    /** 9: attack damage +100% of base, and the bite poisons its target for 40 ticks (decision J2: the original poisoned the biter). */
    public static final class Fangs implements MobTrait {
        public static final int POISON_TICKS = 40;

        @Override
        public void modifiers(LivingEntity mob, MobTraitModifiers m) {
            m.add(Attributes.ATTACK_DAMAGE, 1.0, Operation.ADD_MULTIPLIED_BASE);
        }

        @Override
        public float onAttack(LivingEntity mob, LivingEntity target, DamageSource source, float amount) {
            if (source.getDirectEntity() == mob) {
                target.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TICKS, 0));
            }
            return amount;
        }
    }
}
