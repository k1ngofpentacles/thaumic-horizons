package dev.movingcastle.thaumichorizons.species;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.EatBlockGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code EntitySheeder extends EntitySpider implements IShearable}: a spider that wears silk instead of wool. It climbs
 * walls (the spider), grazes, follows wheat and is shorn with shears for 2-5 string; the silk regrows when it eats grass.
 *
 * <p>Behaviour as the original: it never goes for players, but a hit sheeder fights back (the spider's attack and leap stay;
 * "behaviourally indistinguishable from a sheep" is not true, kept as the original's deliberate-looking quirk). A hit sheeder
 * that has no target left panics like a sheep. It is livestock, not a monster: its entity type is a creature, it does not despawn
 * on peaceful (the original resurrected it with a hack) and it does not stop a player sleeping. It dies leaving 1 string when
 * it still wears its silk (no looting extras).
 */
public class Sheeder extends Spider implements Shearable {
    private static final EntityDataAccessor<Boolean> DATA_SHEARED = SynchedEntityData.defineId(Sheeder.class, EntityDataSerializers.BOOLEAN);

    public Sheeder(EntityType<? extends Spider> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHEARED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.4F));
        goalSelector.addGoal(3, new PanicGoal(this, 1.25));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, Ingredient.of(Items.WHEAT), false));
        goalSelector.addGoal(5, new EatBlockGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    public boolean isSheared() {
        return entityData.get(DATA_SHEARED);
    }

    public void setSheared(boolean sheared) {
        entityData.set(DATA_SHEARED, sheared);
    }

    /** The silk grows back when the eat-grass goal completes (the vanilla sheep hook). */
    @Override
    public void ate() {
        super.ate();
        setSheared(false);
    }

    @Override
    public boolean readyForShearing() {
        return isAlive() && !isSheared();
    }

    /** 2-5 string, the shear sound; the original's {@code onSheared}. */
    @Override
    public void shear(SoundSource source) {
        level().playSound(null, this, SoundEvents.SHEEP_SHEAR, source, 1.0F, 1.0F);
        setSheared(true);
        int count = 2 + random.nextInt(4);
        for (int i = 0; i < count; i++) {
            ItemEntity item = spawnAtLocation(Items.STRING, 1);
            if (item != null) {
                item.setDeltaMovement(item.getDeltaMovement().add((random.nextFloat() - random.nextFloat()) * 0.1F, random.nextFloat() * 0.05F,
                        (random.nextFloat() - random.nextFloat()) * 0.1F));
            }
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.SHEARS)) {
            if (!level().isClientSide && readyForShearing()) {
                shear(SoundSource.PLAYERS);
                gameEvent(GameEvent.SHEAR, player);
                held.hurtAndBreak(1, player, getSlotForHand(hand));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!isSheared()) {
            spawnAtLocation(Items.STRING);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Sheared", isSheared());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSheared(tag.getBoolean("Sheared"));
    }

    @Override
    @Nullable
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        SpawnGroupData out = super.finalizeSpawn(level, difficulty, reason, data);
        // the spider's own spawn extras (a skeleton jockey, a random potion effect) are not a sheeder's
        for (Entity passenger : getPassengers()) {
            passenger.discard();
        }
        removeAllEffects();
        return out;
    }

    // a livestock animal among the monsters' class: no hostile sound category, no despawn on peaceful, no sleep prevention
    @Override
    public SoundSource getSoundSource() {
        return SoundSource.NEUTRAL;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean isPreventingPlayerRest(Player player) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SHEEP_AMBIENT;
    }
}
