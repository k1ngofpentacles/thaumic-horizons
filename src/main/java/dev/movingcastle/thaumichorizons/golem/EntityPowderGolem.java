package dev.movingcastle.thaumichorizons.golem;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.golem.GolemProperties;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import com.leclowndu93150.thaumaturge.registry.TTGolemParts;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.damagesource.DamageTypes;

/**
 * A golem made from a block by Animation Powder or the Animation focus (original {@code EntityGolemTH}). It is a Thaumaturge golem
 * (so seals, tasks, the bell and the golem API come from the host) with a block skin, stats from the block's {@link GolemType}, and a
 * timer. While temporary it only follows its owner and fights; any golem seal item used on it makes it permanent (config), after which
 * it claims seal tasks like any other golem. Death and expiry return the block ({@link #returnBlock}).
 */
public class EntityPowderGolem extends EntityThaumaturgeGolem implements dev.movingcastle.thaumichorizons.planar.RiftBlockEntity.RiftMarker {
    private static final EntityDataAccessor<BlockState> BLOCK = SynchedEntityData.defineId(EntityPowderGolem.class, EntityDataSerializers.BLOCK_STATE);
    private static final EntityDataAccessor<Byte> TYPE = SynchedEntityData.defineId(EntityPowderGolem.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(EntityPowderGolem.class, EntityDataSerializers.BYTE);
    private static final int PERMANENT = 1;
    private static final int BERSERK = 2;
    private static final int KABOOM = 4;

    /** Remaining life in ticks while temporary (server only; saved). */
    private int ticksLeft;
    private boolean blockReturned;
    private boolean pickingUp;
    private boolean dropping;
    /** Voidling only: how many warning steps have passed (0 to 3; saved). */
    private int voidCount;

    public EntityPowderGolem(EntityType<? extends EntityPowderGolem> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BLOCK, Blocks.STONE.defaultBlockState());
        builder.define(TYPE, (byte) GolemType.ROCK.ordinal());
        builder.define(FLAGS, (byte) 0);
    }

    // ------------------------------------------------------------------ state

    public BlockState getBlockState() {
        return this.entityData.get(BLOCK);
    }

    public GolemType getGolemType() {
        return GolemType.byId(this.entityData.get(TYPE));
    }

    public boolean isPermanent() {
        return (this.entityData.get(FLAGS) & PERMANENT) != 0;
    }

    public boolean isTemporary() {
        return !isPermanent();
    }

    public boolean isBerserk() {
        return (this.entityData.get(FLAGS) & BERSERK) != 0;
    }

    public boolean isKaboom() {
        return (this.entityData.get(FLAGS) & KABOOM) != 0;
    }

    public int ticksLeft() {
        return this.ticksLeft;
    }

    public void setTicksLeft(int ticks) {
        this.ticksLeft = ticks;
    }

    private void setFlag(int mask, boolean on) {
        int f = this.entityData.get(FLAGS);
        this.entityData.set(FLAGS, (byte) (on ? f | mask : f & ~mask));
    }

    /** The one build every powder golem has: wooden basic parts with the fighter addon (so the host gives it melee and owner-defence goals). */
    private static GolemProperties build() {
        return new GolemProperties(TTGolemParts.WOOD.get(), TTGolemParts.HEAD_BASIC.get(), TTGolemParts.ARMS_BASIC.get(),
                TTGolemParts.LEGS_WALKER.get(), TTGolemParts.ADDON_FIGHTER.get(), 0);
    }

    /** Server: set up a fresh golem from a block (temporary and following its owner unless {@code permanent}). */
    public void setup(BlockState block, int ticks, boolean berserk, boolean kaboom, boolean permanent, LivingEntity owner) {
        this.entityData.set(BLOCK, block);
        this.entityData.set(TYPE, (byte) GolemMaterials.of(block).ordinal());
        setFlag(BERSERK, berserk);
        setFlag(KABOOM, kaboom);
        setFlag(PERMANENT, permanent);
        this.ticksLeft = permanent ? 0 : ticks;
        if (owner != null) {
            setOwner(owner);
        }
        setValidSpawn();
        setFollowingOwner(!permanent);
        applyBuild(build());
        setHealth(getMaxHealth());
    }

    /** True for a voidling (H7-5): no block, no timer, never permanent, follows its owner, and slowly turns into an Eldritch Guardian. */
    public boolean isVoid() {
        return getGolemType() == GolemType.VOID;
    }

    /** A hungry rift leaves voidlings alone (the voidling is made at a rift; the original pulled it like anything else). */
    @Override
    public boolean ignoredByRift() {
        return isVoid();
    }

    public int voidCount() {
        return this.voidCount;
    }

    public void setVoidCount(int count) {
        this.voidCount = count;
    }

    /** Server: set up a voidling for {@code owner} (original ticksAlive -420: never expires). */
    public void setupVoid(LivingEntity owner) {
        this.entityData.set(BLOCK, Blocks.AIR.defaultBlockState());
        this.entityData.set(TYPE, (byte) GolemType.VOID.ordinal());
        setFlag(PERMANENT, false);
        this.ticksLeft = 0;
        this.voidCount = 0;
        this.blockReturned = true;
        setOwner(owner);
        setValidSpawn();
        setFollowingOwner(true);
        applyBuild(build());
        setHealth(getMaxHealth());
    }

    /** One tick of the voidling's counter (server). */
    private void voidTick(ServerLevel server) {
        if (tickCount % dev.movingcastle.thaumichorizons.planar.craft.Voidling.INTERVAL != 0) {
            return;
        }
        int next = dev.movingcastle.thaumichorizons.planar.craft.Voidling.advance(this.voidCount, tickCount,
                random.nextInt(dev.movingcastle.thaumichorizons.planar.craft.Voidling.ONE_IN));
        if (next != this.voidCount) {
            stepVoid(server);
        }
    }

    /** Takes one step of the counter: a warning to the owner, or at the last step the turn into a guardian. */
    public void stepVoid(ServerLevel server) {
        if (this.voidCount >= dev.movingcastle.thaumichorizons.planar.craft.Voidling.TURN) {
            dev.movingcastle.thaumichorizons.planar.craft.Voidling.turn(server, this);
            return;
        }
        dev.movingcastle.thaumichorizons.planar.craft.Voidling.warn(server, this, this.voidCount);
        this.voidCount++;
    }

    /** Server: temporary to permanent (a normal Thaumaturge golem that claims seal tasks); keeps block skin, stats and health. */
    public void makePermanent() {
        setFlag(PERMANENT, true);
        this.ticksLeft = 0;
        setFollowingOwner(false);
        setTarget(null);
        updateEntityAttributes();
    }

    // ------------------------------------------------------------------ stats and goals

    @Override
    public void updateEntityAttributes() {
        super.updateEntityAttributes();   // host: stats from the build, restriction, and a full goal rebuild (follow or tasks, melee)
        GolemType type = getGolemType();
        setBase(Attributes.MAX_HEALTH, type.health);
        setBase(Attributes.ARMOR, type.armor);
        setBase(Attributes.MOVEMENT_SPEED, type.speed);
        setBase(Attributes.ATTACK_DAMAGE, 2 + type.strength);   // original: 2 + golem strength
        if (getHealth() > getMaxHealth()) {
            setHealth(getMaxHealth());
        }
        if (level().isClientSide()) {
            return;
        }
        openDoorsInNavigation();
        java.util.function.Predicate<LivingEntity> swelling = c -> c instanceof Creeper creeper && creeper.getSwellDir() > 0;
        java.util.function.Predicate<LivingEntity> any = EntitySelector.NO_CREATIVE_OR_SPECTATOR::test;
        goalSelector.addGoal(0, new AvoidEntityGoal<Creeper>(this, Creeper.class, swelling, 8.0F, 1.2, 1.4, any));
        goalSelector.addGoal(5, new GolemDoorGoal(this));
        if (isTemporary() && isFollowingOwner()) {   // coreless golems, voidlings too: our goal in place of the host's
            goalSelector.removeAllGoals(g -> g instanceof com.leclowndu93150.thaumaturge.content.entity.construct.ConstructFollowOwnerGoal);
            float near = isKaboom() ? 8.0F : 2.0F;   // original: a golem about to explode keeps its distance
            float start = isVoid() ? dev.movingcastle.thaumichorizons.planar.craft.Voidling.FOLLOW_DISTANCE : near;
            goalSelector.addGoal(3, new GolemFollowOwnerGoal(this, 1.0, start, near));
        }
        if (isFollowingOwner()) {
            targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false, this::hostileTarget));
        }
        if (isBerserk()) {
            targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, this::berserkTarget));
        }
    }

    /**
     * Lets paths lead through closed wooden doors. With Sable present the host wraps its navigation in {@code GolemSpaceNavigation}
     * (ship decks), which hands ordinary terrain to an inner navigation it keeps private: build the wrapper again around one that may
     * open doors. Powder golems are always walkers. Runs after each host rebuild.
     */
    private void openDoorsInNavigation() {
        if (this.navigation instanceof GroundPathNavigation plain) {   // no Sable: the host uses the plain one
            plain.setCanOpenDoors(true);
            return;
        }
        boolean floats = this.navigation.canFloat();   // set by the host's FloatGoal
        GroundPathNavigation ground = new GroundPathNavigation(this, level());
        ground.setCanOpenDoors(true);
        ground.setCanFloat(floats);
        // A host without the wrapper class (early 1.1.1 build): plain ground navigation, no ship decks.
        this.navigation = SpaceNavigationGuard.available() ? SpaceNavigationLink.wrap(this, level(), ground) : ground;
        this.navigation.setCanFloat(floats);
    }

    private void setBase(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, double value) {
        var instance = getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }

    private boolean hostileTarget(LivingEntity target) {
        return target.isAlive() && !isAlliedTo(target);
    }

    /** Ownership by UUID (the host compares the looked-up entity, which fails for a player not in the entity lookup). */
    @Override
    public boolean isOwner(LivingEntity entity) {
        return isOwned() && entity.getUUID().equals(getOwnerUUID());
    }

    /** Berserk: anything but the owner, its allies and the owner's other golems. */
    public boolean berserkTarget(LivingEntity target) {
        if (!target.isAlive() || target.getUUID().equals(getOwnerUUID()) || isAlliedTo(target) || target == this) {
            return false;
        }
        return !(target instanceof OwnableEntity pet && pet.getOwnerUUID() != null && pet.getOwnerUUID().equals(getOwnerUUID()));
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        float before = getHealth();
        super.tick();
        if (level().isClientSide() || isRemoved()) {
            return;
        }
        // the host heals 1 per 100 ticks; this golem heals by its type's own delay instead
        if (tickCount % 100 == 0 && getHealth() == before + 1.0F) {
            setHealth(before);
        }
        if (tickCount % getGolemType().regenDelay == 0 && getHealth() < getMaxHealth()) {
            heal(1.0F);
        }
        if (isTemporary() && this.ticksLeft > 0 && --this.ticksLeft == 0) {
            expire();
        }
        if (isVoid() && level() instanceof ServerLevel server && !isRemoved()) {
            voidTick(server);
        }
    }

    /** De-animate now: the block returns (or explodes) and the golem goes. Time up, or the bell. */
    public void expire() {
        if (!(level() instanceof ServerLevel server) || isRemoved()) {
            return;
        }
        server.playSound(null, getX(), getY(), getZ(), TTSounds.CRAFTFAIL.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        server.sendParticles(ParticleTypes.POOF, getX(), getY(0.5), getZ(), 12, 0.2, 0.3, 0.2, 0.02);
        returnBlock(server);
        releaseHeld();
        discard();
    }

    private void releaseHeld() {
        if (getTask() != null) {
            getTask().release();
            setTask(null);
        }
        dropCarried();
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (level() instanceof ServerLevel server) {
            returnBlock(server);
        }
    }

    /**
     * Original {@code die()}: a TNT golem explodes (size 4), a Detonation golem explodes (size 3), otherwise the block goes back
     * where the golem stands, else into the first air cell of the 3x3 around, one below, one above. When none is free the original lost
     * the block; here it drops as an item. Explosions respect the mob-griefing rule (deviation).
     */
    public void returnBlock(ServerLevel level) {
        if (this.blockReturned || isVoid()) {
            return;
        }
        this.blockReturned = true;
        BlockState state = getBlockState();
        if (getGolemType() == GolemType.TNT) {
            level.explode(this, getX(), getY(0.5), getZ(), 4.0F, Level.ExplosionInteraction.MOB);
            return;
        }
        if (isKaboom()) {
            level.explode(this, getX(), getY(0.5), getZ(), 3.0F, Level.ExplosionInteraction.MOB);
            return;
        }
        BlockPos base = new BlockPos((int) Math.round(getX() - 0.5), (int) Math.round(getY()), (int) Math.round(getZ() - 0.5));
        BlockPos spot = null;
        if (level.getBlockState(base).isAir()) {
            spot = base;
        }
        for (int dy : new int[] {0, -1, 1}) {
            for (int dx = -1; dx <= 1 && spot == null; dx++) {
                for (int dz = -1; dz <= 1 && spot == null; dz++) {
                    BlockPos p = base.offset(dx, dy, dz);
                    if (level.getBlockState(p).isAir()) {
                        spot = p;
                    }
                }
            }
        }
        if (spot != null) {
            level.setBlock(spot, state, Block.UPDATE_ALL);
            level.levelEvent(2001, spot, Block.getId(state));
        } else {
            spawnAtLocation(new ItemStack(state.getBlock()));
        }
    }

    // ------------------------------------------------------------------ interaction

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (isRemoved() || held.is(Items.NAME_TAG) || !isOwner(player)) {
            return super.mobInteract(player, hand);
        }
        boolean seal = held.getItem() instanceof ItemSealPlacer && GolemConfig.sealBinding();
        boolean bell = held.is(TTItems.GOLEM_BELL.get());
        if (isVoid() && (seal || bell)) {
            return InteractionResult.PASS;   // a voidling takes no seals and is not rung back into an item
        }
        if (isTemporary() && (seal || bell || player.isShiftKeyDown())) {
            if (level().isClientSide()) {
                return InteractionResult.SUCCESS;
            }
            if (seal) {
                if (!player.hasInfiniteMaterials()) {
                    held.shrink(1);
                }
                makePermanent();
                playSound(TTSounds.UPGRADE.get(), 0.5F, 1.0F);
                player.swing(hand, true);
            } else {
                expire();   // bell, or sneak-click: the block goes back (a temporary golem is never packed into an item)
            }
            return InteractionResult.CONSUME;
        }
        if (isPermanent() && player.isShiftKeyDown() && !level().isClientSide()) {
            this.pickingUp = true;   // the host drops its own placer item; spawnAtLocation swaps it for ours
            try {
                return super.mobInteract(player, hand);
            } finally {
                this.pickingUp = false;
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public ItemEntity spawnAtLocation(ItemStack stack, float yOffset) {
        if (this.pickingUp && stack.is(TTItems.GOLEM_PLACER.get())) {
            this.blockReturned = true;   // packed into the item: no block to return
            return super.spawnAtLocation(PowderGolems.pack(this), yOffset);
        }
        if (this.dropping && yOffset == 0.25F) {
            return null;   // the host's death drop of the default build's parts (0.25 offset); accessories use 0.5
        }
        return super.spawnAtLocation(stack, yOffset);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean playerKill) {
        this.dropping = true;
        try {
            super.dropCustomDeathLoot(level, source, playerKill);
        } finally {
            this.dropping = false;
        }
    }

    // ------------------------------------------------------------------ combat

    @Override
    public boolean fireImmune() {
        return getGolemType().fireproof || super.fireImmune();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && getGolemType() == GolemType.CACTUS && !source.is(DamageTypes.THORNS) && source.getEntity() instanceof LivingEntity attacker
                && attacker != this && !(level().isClientSide())) {
            attacker.hurt(damageSources().thorns(this), 2.0F + random.nextInt(2));
            level().playSound(null, attacker.getX(), attacker.getY(), attacker.getZ(), net.minecraft.sounds.SoundEvents.THORNS_HIT,
                    attacker.getSoundSource(), 0.5F, 1.0F);
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && getGolemType() == GolemType.WEB && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 0));
        }
        return hit;
    }

    @Override
    protected Component getTypeName() {
        if (isVoid()) {
            return Component.translatable("entity.thaumichorizons.voidling");
        }
        return Component.translatable("entity.thaumichorizons.powder_golem", getBlockState().getBlock().getName());
    }

    // ------------------------------------------------------------------ save data

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("pg_block", NbtUtils.writeBlockState(getBlockState()));
        tag.putByte("pg_flags", this.entityData.get(FLAGS));
        tag.putInt("pg_ticks", this.ticksLeft);
        tag.putBoolean("pg_returned", this.blockReturned);
        tag.putBoolean("pg_void", isVoid());
        tag.putInt("pg_void_count", this.voidCount);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("pg_block")) {
            BlockState state = NbtUtils.readBlockState(registryAccess().lookupOrThrow(Registries.BLOCK), tag.getCompound("pg_block"));
            this.entityData.set(BLOCK, state);
            this.entityData.set(TYPE, (byte) GolemMaterials.of(state).ordinal());
        }
        this.entityData.set(FLAGS, tag.getByte("pg_flags"));
        this.ticksLeft = tag.getInt("pg_ticks");
        this.blockReturned = tag.getBoolean("pg_returned");
        if (tag.getBoolean("pg_void")) {
            this.entityData.set(TYPE, (byte) GolemType.VOID.ordinal());
            this.voidCount = tag.getInt("pg_void_count");
        }
        updateEntityAttributes();
    }

    /** For tests: how many follow-owner goals this golem has (one when following). */
    public int followGoalCount() {
        return (int) goalSelector.getAvailableGoals().stream()
                .filter(g -> g.getGoal() instanceof GolemFollowOwnerGoal
                        || g.getGoal() instanceof com.leclowndu93150.thaumaturge.content.entity.construct.ConstructFollowOwnerGoal).count();
    }

    /** For tests: a predicate-free check that the host's task goals are present (a permanent golem) or absent (temporary). */
    public boolean hasTaskGoals() {
        return goalSelector.getAvailableGoals().stream()
                .anyMatch(g -> g.getGoal() instanceof com.leclowndu93150.thaumaturge.content.golem.ai.TaskGoal);
    }
}
