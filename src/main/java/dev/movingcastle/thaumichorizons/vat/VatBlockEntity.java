package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.entity.ThaumaturgeEntityTypeTags;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTrait;
import com.leclowndu93150.thaumaturge.api.entity.trait.MobTraits;
import com.leclowndu93150.thaumaturge.api.recipe.ResearchGate;
import com.leclowndu93150.thaumaturge.content.entity.EntityPech;
import com.leclowndu93150.thaumaturge.content.entity.WispEntity;
import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.content.infusion.InstabilityEvents;
import com.leclowndu93150.thaumaturge.mixin.world.entity.MobAccessor;
import com.leclowndu93150.thaumaturge.registry.TTMobTraits;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THVat;
import dev.movingcastle.thaumichorizons.soul.SoulPad;
import dev.movingcastle.thaumichorizons.soul.Souls;
import dev.movingcastle.thaumichorizons.vat.trait.InfusionTraits;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import dev.movingcastle.thaumichorizons.api.vat.PlayerRitual;
import dev.movingcastle.thaumichorizons.api.vat.PlayerRituals;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * The vat's controller (original {@code TileVat}, at the top centre of the 3x4x3). Holds the occupant as entity data (never
 * spawned while inside, as the original), the reagent slots, the essentia in the tank and the mode: 0 curative, 1
 * incarnation (2, creature infusion, comes next cycle). Curative aspects follow decision J6: Victus alone heals 2 hearts,
 * Victus with Alkimia 4 hearts and cures; Desiderium (J2: consumed) feeds a player; undead take Exanimis (4 hearts, cure)
 * or Mortuus (2 hearts).
 */
public class VatBlockEntity extends BlockEntity implements SoulPad {
    public static final int MODE_CURATIVE = 0;
    public static final int MODE_INCARNATION = 1;
    /** Creature infusion running (original mode 2). */
    public static final int MODE_INFUSION = 2;
    /** A Corpse Effigy is being revived (original mode 3): 16 Victus and at least 80 ticks. */
    public static final int MODE_REVIVAL = 3;
    /** A revived effigy stands by (original mode 4): the Soul Beacon target, a soul jar's villager, the self-infusion ritual (H4). */
    public static final int MODE_STANDBY = 4;
    public static final float SELF_INFUSION_HEALTH = 20.0F;
    public static final int SELF_INFUSION_SLOTS = 12;
    /** Victus asked for by the revival (original LIFE 8 + HEAL 8, both our Victus). */
    public static final int REVIVAL_VICTUS = 16;
    public static final int REVIVAL_TICKS = 80;
    private static final int WHITE = 0xFFFFFF;
    private static final int EFFIGY_RED = 0xFF1522;
    /**
     * H4 hook: called with the player and the vat's stored self-infusion ids when a reincarnated player takes the body (the ids are
     * zeros until H4 fills them). The array is a copy; the vat clears its own afterwards.
     */
    public static final List<BiConsumer<ServerPlayer, int[]>> SELF_INFUSION_HOOKS = new CopyOnWriteArrayList<>();
    /** Ticks between draws from adjacent conduits, as the Centrifuge. */
    private static final int DRAW_INTERVAL = 5;
    /** Ticks a lone Victus waits for an Alkimia before it heals alone. */
    private static final int SETTLE_TICKS = 10;
    private static final int GROW_TICKS = 800;
    private static final int PULL = 128;
    private static final ResourceLocation JAR = ThaumicHorizons.id("soul_jar");

    private int mode;
    private int progress;
    private float selfInfusionHealth = SELF_INFUSION_HEALTH;
    private int[] selfInfusions = new int[SELF_INFUSION_SLOTS];
    @Nullable
    private CompoundTag occupantTag;
    @Nullable
    private UUID occupantPlayer;
    @Nullable
    private Entity occupantEntity;
    private final Map<ResourceKey<IAspect>, Integer> tank = new LinkedHashMap<>();
    private final Map<ResourceKey<IAspect>, Integer> costs = new LinkedHashMap<>();
    private Map<ResourceKey<IAspect>, Integer> demand = new LinkedHashMap<>();
    private boolean demandDirty = true;
    private int settle;
    /** The seated player object (transient; found again by UUID after a relog). */
    @Nullable
    private Player seated;
    private final SimpleContainer inv = new SimpleContainer(2);
    private final IItemHandler proxy = new Proxy();
    /** The creature infusion in progress (mode 2), or null. */
    @Nullable
    private VatRitual ritual;

    public VatBlockEntity(BlockPos pos, BlockState state) {
        super(THVat.CONTROLLER.get(), pos, state);
        inv.addListener(c -> {
            demandDirty = true;
            sync();
        });
    }

    // ------------------------------------------------------------------ accessors

    public int mode() {
        return mode;
    }

    public int progress() {
        return progress;
    }

    public SimpleContainer inventory() {
        return inv;
    }

    public IItemHandler items() {
        return proxy;
    }

    public int tankAmount(ResourceKey<IAspect> aspect) {
        return tank.getOrDefault(aspect, 0);
    }

    public float selfInfusionHealth() {
        return selfInfusionHealth;
    }

    /** The stored self-infusion ids (H4 fills them; a copy). */
    public int[] selfInfusions() {
        return selfInfusions.clone();
    }

    /** H4 entry (and test hook): record an infusion id in the first free self-infusion slot; false when all twelve are full. */
    public boolean addSelfInfusion(int id) {
        for (int i = 0; i < selfInfusions.length; i++) {
            if (selfInfusions[i] == 0) {
                selfInfusions[i] = id;
                sync();
                return true;
            }
        }
        return false;
    }

    /** Test hook and H4 entry: put the vat into standby as a finished revival would. */
    public void enterStandby() {
        mode = MODE_STANDBY;
        progress = 0;
        selfInfusionHealth = SELF_INFUSION_HEALTH;
        selfInfusions = new int[SELF_INFUSION_SLOTS];
        tank.clear();
        costs.clear();
        demand = new LinkedHashMap<>();
        demandDirty = false;
        sync();
    }

    public boolean hasOccupant() {
        return occupantPlayer != null || occupantTag != null;
    }

    @Nullable
    public VatRitual ritual() {
        return ritual;
    }

    /** Instability of the running infusion, for the matrix's jitter (0 when none runs). */
    public int ritualInstability() {
        return ritual == null ? 0 : ritual.instability;
    }

    public int ritualCraftCount() {
        return ritual == null ? 0 : ritual.craftCount;
    }

    /** Test hook: the essentia the vat is currently holding. */
    public Map<ResourceKey<IAspect>, Integer> tank() {
        return tank;
    }

    /** What the running incarnation demands besides Victus: the sample's earlier infusion costs. */
    public Map<ResourceKey<IAspect>, Integer> incarnationCosts() {
        return costs;
    }

    @Nullable
    public CompoundTag occupantData() {
        return occupantTag;
    }

    @Nullable
    public UUID occupantPlayer() {
        return occupantPlayer;
    }

    /** Test hook: put a creature in as if a jar had been emptied into the vat. */
    public void setOccupant(CompoundTag entityData) {
        occupantTag = entityData.copy();
        occupantEntity = null;
        demandDirty = true;
        sync();
    }

    public static boolean isJar(ItemStack stack) {
        return !stack.isEmpty() && BuiltInRegistries.ITEM.getOptional(JAR).map(stack::is).orElse(false);
    }

    public static boolean isSample(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(THItems.CORPSE_EFFIGY.get()) || stack.has(THDataComponents.CRITTER.get()) || stack.is(Items.BEEF) || stack.is(Items.PORKCHOP)
                || stack.is(Items.CHICKEN));
    }

    public static boolean isNutrients(ItemStack stack) {
        return stack.is(THItems.NUTRIENTS.get());
    }

    /** The occupant as a living entity: the player, or the creature rebuilt from its data on first use. */
    @Nullable
    public LivingEntity occupant(Level level) {
        if (occupantPlayer != null) {
            Player ref = seated;
            if (ref != null && !ref.isRemoved() && ref.getUUID().equals(occupantPlayer)) {
                return ref;
            }
            seated = level.getPlayerByUUID(occupantPlayer);
            return seated;
        }
        if (occupantTag == null) {
            return null;
        }
        if (occupantEntity == null) {
            occupantEntity = EntityType.create(occupantTag, level).orElse(null);
            if (occupantEntity != null) {
                occupantEntity.clearFire();
            }
        }
        return occupantEntity instanceof LivingEntity living ? living : null;
    }

    // ------------------------------------------------------------------ essentia

    /** How many more units of {@code aspect} the vat is asking for. */
    public int roomFor(ResourceKey<IAspect> aspect) {
        return Math.max(0, demand.getOrDefault(aspect, 0) - tank.getOrDefault(aspect, 0));
    }

    public boolean wantsEssentia() {
        for (Map.Entry<ResourceKey<IAspect>, Integer> e : demand.entrySet()) {
            if (e.getValue() > tank.getOrDefault(e.getKey(), 0)) {
                return true;
            }
        }
        return false;
    }

    /** Take up to {@code count} units into the tank; returns how many were taken. */
    public int accept(ResourceKey<IAspect> aspect, int count, boolean simulate) {
        int add = Math.min(count, roomFor(aspect));
        if (add > 0 && !simulate) {
            tank.merge(aspect, add, Integer::sum);
            if (ritual != null) {
                ritual.arrived = true;
            }
            setChanged();
        }
        return add;
    }

    private boolean take(ResourceKey<IAspect> aspect, int n) {
        int have = tank.getOrDefault(aspect, 0);
        if (have < n) {
            return false;
        }
        if (have == n) {
            tank.remove(aspect);
        } else {
            tank.put(aspect, have - n);
        }
        return true;
    }

    private static final List<Holder<MobEffect>> NEGATIVE = List.of(MobEffects.POISON, MobEffects.BLINDNESS, MobEffects.HUNGER,
            MobEffects.WEAKNESS, MobEffects.WITHER, MobEffects.CONFUSION, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.DIG_SLOWDOWN,
            TTMobEffects.BLURRED_VISION, TTMobEffects.INFECTIOUS_VIS_EXHAUST, TTMobEffects.FLUX_TAINT, TTMobEffects.THAUMARHIA,
            TTMobEffects.VIS_EXHAUST);

    private static boolean hasNegative(LivingEntity e) {
        for (Holder<MobEffect> h : NEGATIVE) {
            if (e.hasEffect(h)) {
                return true;
            }
        }
        return false;
    }

    private static void cure(LivingEntity e) {
        for (Holder<MobEffect> h : NEGATIVE) {
            e.removeEffect(h);
        }
    }

    private void refreshDemand(ServerLevel level) {
        demandDirty = false;
        Map<ResourceKey<IAspect>, Integer> d = new LinkedHashMap<>();
        if (mode == MODE_REVIVAL) {
            d.put(TTAspects.VICTUS, REVIVAL_VICTUS);
        } else if (mode == MODE_INFUSION && ritual != null) {
            d.putAll(ritual.aspects);
        } else if (mode == MODE_INCARNATION && !hasOccupant()) {
            d.put(TTAspects.VICTUS, 4);
            costs.forEach((k, v) -> d.merge(k, v, Integer::sum));
        } else if (mode == MODE_CURATIVE) {
            LivingEntity occ = occupant(level);
            if (occ != null) {
                boolean hurt = occ.getHealth() < occ.getMaxHealth();
                boolean neg = hasNegative(occ);
                if (occ.getType().is(EntityTypeTags.UNDEAD)) {
                    if (hurt || neg) {
                        d.put(TTAspects.EXANIMIS, 1);
                    }
                    if (hurt) {
                        d.put(TTAspects.MORTUUS, 1);
                    }
                } else {
                    if (hurt || neg) {
                        d.put(TTAspects.VICTUS, 1);
                        d.put(TTAspects.ALKIMIA, 1);
                    }
                    if (occ instanceof ServerPlayer p && p.getFoodData().needsFood()) {
                        d.put(TTAspects.DESIDERIUM, 1);
                    }
                }
            }
        }
        demand = d;
    }

    // ------------------------------------------------------------------ ticking

    public static void clientTick(Level level, BlockPos pos, BlockState state, VatBlockEntity be) {
        if (be.progress > 0) {
            be.progress--;
        }
        if (be.mode == MODE_INCARNATION && level.random.nextInt(3) == 0) {
            RandomSource r = level.random;
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.6, pos.getY() - 1.0 - r.nextDouble() * 2.0,
                    pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.6, 0.0, 0.02, 0.0);
        }
        if (be.mode == MODE_INFUSION) {
            RandomSource r = level.random;
            if (level.getGameTime() % 65 == 0) {
                level.playLocalSound(pos, TTSounds.INFUSER.get(), SoundSource.BLOCKS, 0.5F, 1.0F, false);
            }
            // runes drifting up round the subject (original blockRunes at y-2, every tick)
            level.addParticle(ParticleTypes.ENCHANT, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 2.0, pos.getY() - 1.5,
                    pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 2.0, 0.0, 0.6, 0.0);
            if (r.nextInt(200) <= be.ritualInstability()) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 1.5, pos.getY() + 1.0 + r.nextDouble(),
                        pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 1.5, 0.0, 0.0, 0.0);
            }
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, VatBlockEntity be) {
        if (level instanceof ServerLevel server) {
            be.runServer(server);
        }
    }

    private boolean idle() {
        if (mode == MODE_STANDBY) {
            return true;   // a revived effigy waits for a beacon, a jar or a hand: nothing to do per tick
        }
        return mode == MODE_CURATIVE && progress <= 0 && !hasOccupant()
                && !(isSample(inv.getItem(0)) && (isNutrients(inv.getItem(1)) || isEffigy(inv.getItem(0))));
    }

    private void runServer(ServerLevel level) {
        if (idle()) {
            return;
        }
        if (progress > 0) {
            progress--;
        }
        long time = level.getGameTime();
        if (mode == MODE_CURATIVE) {
            if (hasOccupant()) {
                curative(level);
            } else if (isEffigy(inv.getItem(0))) {
                startRevival();   // checked before incarnation, as the original: no nutrients needed
            } else if (progress <= 0 && isSample(inv.getItem(0)) && isNutrients(inv.getItem(1))) {
                startIncarnation();
            }
        } else if (mode == MODE_INCARNATION) {
            incarnation(level);
        } else if (mode == MODE_INFUSION) {
            infusion(level);
        } else if (mode == MODE_REVIVAL) {
            revival(level);
        }
        // a player's hunger and health move on their own; an offline seated player has no demand (the seat stays), so once it is empty
        // there is nothing to recompute per tick (same result as before, launch audit B3)
        boolean watchPlayer = occupantPlayer != null && (!demand.isEmpty() || occupant(level) != null);
        if (demandDirty || watchPlayer || time % DRAW_INTERVAL == 0) {
            refreshDemand(level);
        }
        if ((progress <= 0 || mode == MODE_REVIVAL) && time % DRAW_INTERVAL == 0 && wantsEssentia()) {
            draw(level);
        }
    }

    private void draw(ServerLevel level) {
        for (BlockPos p : VatStructure.inlets(worldPosition)) {
            if (level.getBlockEntity(p) instanceof VatInletBlockEntity inlet && inlet.drawFromNeighbours(level, this) > 0) {
                level.sendParticles(ParticleTypes.BUBBLE, worldPosition.getX() + 0.5, worldPosition.getY() - 2.0, worldPosition.getZ() + 0.5,
                        6, 0.25, 0.4, 0.25, 0.02);
            }
        }
    }

    // ------------------------------------------------------------------ curative (mode 0)

    private void curative(ServerLevel level) {
        LivingEntity occ = occupant(level);
        if (occ == null) {
            if (occupantPlayer != null) {
                // offline: keep the seat, nothing to heal
                return;
            }
            occupantTag = null;
            occupantEntity = null;
            demandDirty = true;
            sync();
            return;
        }
        if (occupantPlayer != null && (!occ.isAlive() || occ.distanceToSqr(Vec3.atCenterOf(worldPosition.below(2))) > 9.0)) {
            occupantPlayer = null;
            demandDirty = true;
            sync();
            return;
        }
        if (occ.isOnFire()) {
            occ.clearFire();
        }
        if (progress > 0) {
            return;
        }
        boolean changed = false;
        boolean hurt = occ.getHealth() < occ.getMaxHealth();
        boolean neg = hasNegative(occ);
        if (occ.getType().is(EntityTypeTags.UNDEAD)) {
            if ((hurt || neg) && tankAmount(TTAspects.EXANIMIS) >= 1) {
                take(TTAspects.EXANIMIS, 1);
                occ.heal(8.0F);
                cure(occ);
                progress += 40;
                changed = true;
            } else if (hurt && tankAmount(TTAspects.MORTUUS) >= 1) {
                take(TTAspects.MORTUUS, 1);
                occ.heal(4.0F);
                progress += 50;
                changed = true;
            }
        } else {
            if ((hurt || neg) && tankAmount(TTAspects.VICTUS) >= 1) {
                if (tankAmount(TTAspects.ALKIMIA) >= 1) {
                    take(TTAspects.VICTUS, 1);
                    take(TTAspects.ALKIMIA, 1);
                    occ.heal(8.0F);
                    cure(occ);
                    progress += hurt ? 40 : 50;
                    settle = 0;
                    changed = true;
                } else if (hurt) {
                    if (++settle >= SETTLE_TICKS) {
                        take(TTAspects.VICTUS, 1);
                        occ.heal(4.0F);
                        progress += 50;
                        settle = 0;
                        changed = true;
                    }
                }
            } else {
                settle = 0;
            }
            if (progress <= 0 && occ instanceof ServerPlayer p && p.getFoodData().needsFood() && tankAmount(TTAspects.DESIDERIUM) >= 1) {
                take(TTAspects.DESIDERIUM, 1);
                p.getFoodData().eat(4, 2.0F);
                progress += 50;
                changed = true;
            }
        }
        if (changed) {
            if (occupantPlayer == null) {
                occupantTag = saveEntity(occ);
            }
            demandDirty = true;
            sync();
        }
    }

    private static CompoundTag saveEntity(Entity e) {
        CompoundTag t = new CompoundTag();
        e.save(t);
        return t;
    }

    // ------------------------------------------------------------------ effigy revival (modes 3 and 4)

    public static boolean isEffigy(ItemStack stack) {
        return !stack.isEmpty() && stack.is(THItems.CORPSE_EFFIGY.get());
    }

    private void startRevival() {
        mode = MODE_REVIVAL;
        progress = REVIVAL_TICKS;
        tank.clear();
        demandDirty = true;
        sync();
    }

    private void revival(ServerLevel level) {
        if (!isEffigy(inv.getItem(0))) {
            mode = MODE_CURATIVE;
            progress = 0;
            tank.clear();
            demandDirty = true;
            sync();
            return;
        }
        if (progress > 0 || tankAmount(TTAspects.VICTUS) < REVIVAL_VICTUS) {
            return;
        }
        BlockPos p = worldPosition;
        level.playSound(null, p, TTSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
        sparkle(level, EFFIGY_RED, p.getY() - 2);
        sparkle(level, EFFIGY_RED, p.getY() - 1);
        ItemStack effigy = inv.getItem(0);
        effigy.shrink(1);
        inv.setItem(0, effigy.isEmpty() ? ItemStack.EMPTY : effigy);
        enterStandby();
    }

    private void sparkle(ServerLevel level, int rgb, int y) {
        level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(((rgb >> 16) & 255) / 255.0F,
                ((rgb >> 8) & 255) / 255.0F, (rgb & 255) / 255.0F), 1.2F), worldPosition.getX() + 0.5, y + 0.5, worldPosition.getZ() + 0.5,
                20, 0.4, 0.4, 0.4, 0.0);
    }

    private static boolean isSoulJar(ItemStack stack) {
        CustomData cd = isJar(stack) ? stack.get(THDataComponents.CRITTER.get()) : null;
        return cd != null && cd.copyTag().getBoolean("th_soul");
    }

    /**
     * A soul jar on a standing-by vat (original {@code activate}, mode 4): the soul takes a villager's body in the vat and the jar
     * comes back empty. Refused while any self-infusion is stored (the original tested slot 1: fixed to slot 0). The villager's
     * profession is the jar's {@code villagerType} (a Lost Soul's bare soul: farmer).
     */
    private boolean useSoulJar(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        if (selfInfusions[0] != 0 || !(level instanceof ServerLevel server)) {
            return false;
        }
        ResourceLocation prof = null;
        CustomData cd = stack.get(THDataComponents.CRITTER.get());
        if (cd != null) {
            prof = ResourceLocation.tryParse(cd.copyTag().getString(Souls.VILLAGER_TYPE));
        }
        VillagerProfession profession = prof == null ? VillagerProfession.FARMER
                : BuiltInRegistries.VILLAGER_PROFESSION.getOptional(prof).orElse(VillagerProfession.FARMER);
        Villager villager = EntityType.VILLAGER.create(server);
        if (villager == null) {
            return false;
        }
        villager.setVillagerData(villager.getVillagerData().setProfession(profession));
        ItemStack empty = stack.copyWithCount(1);
        empty.remove(THDataComponents.CRITTER.get());
        giveBack(player, hand, stack, empty);
        server.playSound(null, worldPosition, TTSounds.WHISPERS.get(), SoundSource.BLOCKS, 1.0F, 0.8F + server.random.nextFloat() * 0.4F);
        sparkle(server, WHITE, worldPosition.getY() - 1);
        sparkle(server, WHITE, worldPosition.getY() - 2);
        occupantTag = saveEntity(villager);
        occupantEntity = null;
        occupantPlayer = null;
        mode = MODE_CURATIVE;
        progress = 0;
        selfInfusionHealth = SELF_INFUSION_HEALTH;
        selfInfusions = new int[SELF_INFUSION_SLOTS];
        demandDirty = true;
        sync();
        return true;
    }

    // ---- SoulPad (the Soul Beacon above the controller)

    @Override
    public boolean ready() {
        return mode == MODE_STANDBY && !hasOccupant();
    }

    @Override
    public Vec3 landing() {
        return new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() - 1.5, worldPosition.getZ() + 0.5);
    }

    @Override
    public void receive(ServerPlayer player) {
        int[] stored = selfInfusions.clone();
        mode = MODE_CURATIVE;
        progress = 0;
        occupantTag = null;
        occupantEntity = null;
        occupantPlayer = player.getUUID();
        seated = player;
        selfInfusions = new int[SELF_INFUSION_SLOTS];
        selfInfusionHealth = SELF_INFUSION_HEALTH;
        demandDirty = true;
        for (BiConsumer<ServerPlayer, int[]> hook : SELF_INFUSION_HOOKS) {
            hook.accept(player, stored.clone());
        }
        sync();
    }

    // ------------------------------------------------------------------ incarnation (mode 1)

    private void startIncarnation() {
        mode = MODE_INCARNATION;
        progress = 40;
        costs.clear();
        CustomData cd = inv.getItem(0).get(THDataComponents.CRITTER.get());
        if (cd != null) {
            costs.putAll(InfusionData.readCosts(cd.copyTag()));
        }
        demandDirty = true;
        sync();
    }

    /** Fallback reader of the clone's earlier infusion costs: a list under {@code "th_costs"} of {aspect, amount} (the contract H1-3 first assumed). */
    public static void readCosts(CompoundTag critter, Map<ResourceKey<IAspect>, Integer> out) {
        if (!critter.contains("th_costs", Tag.TAG_LIST)) {
            return;
        }
        ListTag list = critter.getList("th_costs", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(c.getString("aspect"));
            int amount = c.getInt("amount");
            if (id != null && amount > 0) {
                out.merge(ResourceKey.create(IAspect.REGISTRY_KEY, id), amount, Integer::sum);
            }
        }
    }

    private void incarnation(ServerLevel level) {
        if (hasOccupant()) {
            if (progress <= 0) {
                mode = MODE_CURATIVE;
                demandDirty = true;
                sync();
            }
            return;
        }
        ItemStack sample = inv.getItem(0);
        if (!isSample(sample) || !isNutrients(inv.getItem(1))) {
            mode = MODE_CURATIVE;
            costs.clear();
            demandDirty = true;
            sync();
            return;
        }
        if (progress > 0) {
            return;
        }
        for (Map.Entry<ResourceKey<IAspect>, Integer> e : demand.entrySet()) {
            if (tankAmount(e.getKey()) < e.getValue()) {
                return;
            }
        }
        if (demand.isEmpty()) {
            return;
        }
        Entity clone = createFromSample(level, sample);
        if (clone == null) {
            mode = MODE_CURATIVE;
            costs.clear();
            tank.clear();
            consumeSample();
            demandDirty = true;
            sync();
            return;
        }
        occupantTag = saveEntity(clone);
        occupantEntity = null;
        consumeSample();
        tank.clear();
        costs.clear();
        progress = GROW_TICKS;
        demandDirty = true;
        sync();
    }

    private void consumeSample() {
        ItemStack sample = inv.getItem(0);
        if (isJar(sample)) {
            sample.remove(THDataComponents.CRITTER.get());
            inv.setChanged();
        } else {
            sample.shrink(1);
            inv.setItem(0, sample.isEmpty() ? ItemStack.EMPTY : sample);
        }
        ItemStack nut = inv.getItem(1);
        nut.shrink(1);
        inv.setItem(1, nut.isEmpty() ? ItemStack.EMPTY : nut);
    }

    @Nullable
    private static Entity createFromSample(ServerLevel level, ItemStack sample) {
        CustomData cd = sample.get(THDataComponents.CRITTER.get());
        Entity e;
        if (cd != null) {
            CompoundTag t = cd.copyTag();
            for (String k : new String[]{"Owner", "OwnerUUID", "UUID", "Passengers", "Leash", "th_name", "th_soul", "th_costs"}) {
                t.remove(k);
            }
            e = EntityType.create(t, level).orElse(null);
        } else if (sample.is(Items.BEEF)) {
            e = EntityType.COW.create(level);
        } else if (sample.is(Items.PORKCHOP)) {
            e = EntityType.PIG.create(level);
        } else if (sample.is(Items.CHICKEN)) {
            e = EntityType.CHICKEN.create(level);
        } else {
            e = null;
        }
        if (e instanceof LivingEntity living && living.getHealth() <= 0.0F) {
            living.setHealth(living.getMaxHealth());
        }
        return e;
    }

    // ------------------------------------------------------------------ creature infusion (mode 2)

    /**
     * The original's valid target rule: a living non-player that is not undead, a golem, a merchant or villager, nor of the
     * banned kinds (Ghast, Enderman, Witch, Blaze, Magma Cube, Pech, Wisp, tainted). Decision J2: the ban covers subclasses.
     */
    public static boolean validTarget(@Nullable LivingEntity e) {
        if (e == null || e instanceof Player || e.getType().is(EntityTypeTags.UNDEAD)) {
            return false;
        }
        if (e instanceof AbstractGolem || e instanceof EntityThaumaturgeGolem || e instanceof Merchant || e instanceof Npc) {
            return false;
        }
        if (dev.movingcastle.thaumichorizons.ThaumicHorizonsApi.isBanned(e)) {
            return false;
        }
        return !(e instanceof Ghast || e instanceof EnderMan || e instanceof Witch || e instanceof Blaze || e instanceof MagmaCube
                || e instanceof EntityPech || e instanceof WispEntity || e.getType().is(ThaumaturgeEntityTypeTags.TAINTED));
    }

    /** Instilled Loyalty needs a mind to rewrite: some AI goals, and not a spider, squid or slime (the research text's list). */
    public static boolean hasMind(LivingEntity e) {
        if (!(e instanceof Mob mob) || e instanceof Spider || e instanceof Squid || e instanceof Slime) {
            return false;
        }
        return !((MobAccessor) mob).thaumaturge$getGoalSelector().getAvailableGoals().isEmpty();
    }

    private boolean hasMatrix(Level level) {
        return level.getBlockState(worldPosition.above()).is(THInfusion.VAT_MATRIX.get());
    }

    /**
     * A wand strikes the matrix: start the infusion whose ingredients are on the pedestals (original {@code TileVat.startCraft}).
     * Nothing happens, silently, unless the vat is idle with a valid creature, the pedestals hold exactly one recipe's items,
     * the player has its research and the creature lacks the infusion. Returns whether it started.
     */
    public boolean startInfusion(ServerLevel level, ServerPlayer player) {
        return startInfusion(level, player, player.getUUID());
    }

    /**
     * As {@link #startInfusion(ServerLevel, ServerPlayer)}, with the research checked on {@code player} and the ritual's starter
     * (whose Instilled Loyalty the creature gets) given apart: a Gadomancy Infusion Claw clicks with a fake player and passes its owner.
     */
    public boolean startInfusion(ServerLevel level, ServerPlayer player, UUID starter) {
        if (mode == MODE_STANDBY) {
            return startSelfInfusion(level, player, starter);
        }
        if (mode != MODE_CURATIVE || occupantPlayer != null || !hasMatrix(level)) {
            return false;
        }
        LivingEntity occ = occupant(level);
        if (!validTarget(occ) || InfusionTraits.count(occ) >= InfusionTraits.MAX) {
            return false;
        }
        List<BlockPos> pedestals = VatRitual.pedestals(level, worldPosition);
        List<ItemStack> items = VatRitual.items(level, pedestals);
        if (items.isEmpty()) {
            return false;
        }
        CreatureInfusionRecipe found = null;
        ResourceLocation foundId = null;
        int bestOrder = Integer.MAX_VALUE;
        for (RecipeHolder<CreatureInfusionRecipe> h : dev.movingcastle.thaumichorizons.ThaumicHorizonsApi.allInfusions(level)) {
            CreatureInfusionRecipe r = h.value();
            int order = InfusionTraits.NAMES.indexOf(r.trait().getPath());
            if (order < 0) {
                order = InfusionTraits.NAMES.size();
            }
            if (order >= bestOrder || !r.research().map(g -> ResearchGate.passes(player, g)).orElse(true) || !r.matchesItems(items)) {
                continue;
            }
            if (r.species().isPresent()) {
                // H3: a species recipe applies to its one input type only (an output mob is another type)
                if (!BuiltInRegistries.ENTITY_TYPE.getKey(occ.getType()).equals(r.species().get().input())) {
                    continue;
                }
            } else if (MobTraits.has(occ, ResourceKey.create(MobTrait.REGISTRY_KEY, r.trait()))) {
                continue;
            }
            if (r.trait().equals(InfusionTraits.INSTILLED_LOYALTY.getId()) && !hasMind(occ)) {
                continue;
            }
            found = r;
            foundId = h.id();
            bestOrder = order;
        }
        if (found == null) {
            return false;
        }
        VatRitual r = new VatRitual(foundId);
        r.recipeInstability = found.instability();
        r.instability = Math.min(VatRitual.MAX_INSTABILITY, Math.max(0, VatRitual.symmetry(level, worldPosition, pedestals)) + found.instability());
        r.aspects.putAll(found.aspectMap());
        for (int i = 0; i < found.components().size(); i++) {
            r.remaining.add(i);
        }
        r.starter = starter;
        ritual = r;
        mode = MODE_INFUSION;
        tank.clear();
        demandDirty = true;
        level.playSound(null, worldPosition, TTSounds.CRAFTSTART.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        sync();
        return true;
    }

    /** Adds to the running ritual's instability, uncapped (original Gadomancy claw: {@code vat.instability += ceil(x * 0.5)}); nothing without a ritual. */
    public void addRitualInstability(int amount) {
        if (ritual != null && !ritual.playerRitual) {   // a player ritual takes no instability
            ritual.instability += amount;
            setChanged();
            sync();
        }
    }

    // ---- self-infusion (H4): the ritual on the standby effigy; same cycle, the effigy's health is what suffers

    /** Whether the infusion id is already stored (the original refuses the same infusion twice). */
    public boolean holdsSelfInfusion(int id) {
        for (int stored : selfInfusions) {
            if (stored == id) {
                return true;
            }
        }
        return false;
    }

    /**
     * A wand strikes the matrix over a vat standing by (original {@code TileVat.startCraft}, mode 4): the self-infusion whose
     * ingredients lie on the pedestals begins, if the player has its research, the infusion is not stored yet and a slot is free.
     */
    private boolean startSelfInfusion(ServerLevel level, ServerPlayer player, UUID starter) {
        if (mode != MODE_STANDBY || hasOccupant() || !hasMatrix(level)) {
            return false;
        }
        List<BlockPos> pedestals = VatRitual.pedestals(level, worldPosition);
        List<ItemStack> items = VatRitual.items(level, pedestals);
        if (items.isEmpty()) {
            return false;
        }
        boolean freeSlot = holdsSelfInfusion(0);   // 0 = a free slot
        SelfInfusionRecipe found = null;
        ResourceLocation foundId = null;
        for (RecipeHolder<SelfInfusionRecipe> h : level.getRecipeManager().getAllRecipesFor(THInfusion.SELF_INFUSION_TYPE.get())) {
            SelfInfusionRecipe r = h.value();
            if (!freeSlot) {
                break;
            }
            if (r.research().map(g -> ResearchGate.passes(player, g)).orElse(true) && !holdsSelfInfusion(r.infusion()) && r.matchesItems(items)) {
                found = r;
                foundId = h.id();
                break;
            }
        }
        if (found == null) {
            return startPlayerRitual(level, player, starter, items);
        }
        VatRitual r = new VatRitual(foundId);
        r.self = true;
        r.recipeInstability = found.instability();
        r.instability = Math.min(VatRitual.MAX_INSTABILITY, Math.max(0, VatRitual.symmetry(level, worldPosition, pedestals)) + found.instability());
        r.aspects.putAll(found.aspectMap());
        for (int i = 0; i < found.components().size(); i++) {
            r.remaining.add(i);
        }
        r.starter = starter;
        ritual = r;
        mode = MODE_INFUSION;
        tank.clear();
        demandDirty = true;
        level.playSound(null, worldPosition, TTSounds.CRAFTSTART.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        sync();
        return true;
    }

    /**
     * A player ritual supplied by another mod (for example Interstice's Signing): each registered {@link PlayerRitual} is asked in
     * turn; the first to answer {@code run} starts, one that answers {@code refused} stops the search (it has told the player why).
     * The subject is {@code player}. No instability at all.
     */
    private boolean startPlayerRitual(ServerLevel level, ServerPlayer player, UUID starter, List<ItemStack> items) {
        for (PlayerRitual pr : PlayerRituals.all()) {
            PlayerRitual.Start start = pr.tryStart(level, player, items);
            if (start instanceof PlayerRitual.Refused) {
                return false;
            }
            if (!(start instanceof PlayerRitual.Run run)) {
                continue;
            }
            RecipeHolder<? extends RitualRecipe> h = run.holder();
            RitualRecipe found = h.value();
            VatRitual r = new VatRitual(h.id());
            r.self = true;
            r.playerRitual = true;
            r.player = player;
            r.playerId = player.getUUID();
            r.recipeInstability = 0;
            r.instability = 0;
            r.aspects.putAll(found.aspectMap());
            for (int i = 0; i < found.components().size(); i++) {
                r.remaining.add(i);
            }
            r.starter = starter;
            ritual = r;
            mode = MODE_INFUSION;
            tank.clear();
            demandDirty = true;
            level.playSound(null, worldPosition, TTSounds.CRAFTSTART.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
            sync();
            return true;
        }
        return false;
    }

    private void finishPlayerRitual(ServerLevel level, VatRitual r, RitualRecipe recipe) {
        ServerPlayer p = r.player(level);
        PlayerRitual owner = VatRitual.owner(recipe);
        endSelfRitual(level);
        if (p != null && owner != null) {
            owner.finish(level, p, recipe);
        }
    }

    private void finishSelfInfusion(ServerLevel level, SelfInfusionRecipe recipe) {
        addSelfInfusion(recipe.infusion());
        endSelfRitual(level);
    }

    /** An interrupted player ritual (USER card H4): no explosion, the husk and its infusions kept; drawn essentia and pulled items are spent. */
    private void abortPlayerRitual() {
        ritual = null;
        mode = MODE_STANDBY;
        tank.clear();
        progress = 0;
        demandDirty = true;
        sync();
    }

    private void endSelfRitual(ServerLevel level) {
        ritual = null;
        mode = MODE_STANDBY;
        tank.clear();
        progress = 0;
        demandDirty = true;
        BlockPos p = worldPosition;
        level.sendParticles(ParticleTypes.ENCHANT, p.getX() + 0.5, p.getY() - 1.0, p.getZ() + 0.5, 40, 0.5, 0.8, 0.5, 0.5);
        level.playSound(null, p, TTSounds.WAND.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        sync();
    }

    private void infusion(ServerLevel level) {
        VatRitual r = ritual;
        boolean self = r != null && r.self;
        LivingEntity occ = self ? null : occupant(level);
        RitualRecipe recipe = r == null ? null : r.recipe(level);
        // an interrupted player ritual (for example Interstice's Signing) just ends: what it drew is spent, the husk is untouched
        // (USER card H4, 2026-12-02); so does one whose owner is no longer registered (recipe null)
        if (r != null && r.playerRitual && (recipe == null || !hasMatrix(level) || r.player(level) == null)) {
            abortPlayerRitual();
            return;
        }
        if (r == null || recipe == null || (!self && occ == null) || !hasMatrix(level)) {
            killSubject(level);
            sync();
            return;
        }
        if (++r.cycle < VatRitual.CYCLE) {
            return;
        }
        r.cycle = 0;
        r.craftCount++;
        BlockPos matrix = worldPosition.above();
        List<BlockPos> pedestals = VatRitual.pedestals(level, worldPosition);
        RandomSource rand = level.getRandom();
        // 1. instability event
        if (VatRitual.eventsEnabled && r.instability > 0 && rand.nextInt(500) <= r.instability) {
            VatRitual.eventsTriggered++;
            InstabilityEvents.trigger(level, matrix, pedestals, -(float) r.instability);
        }
        // 2. subject damage, softened by the vis the aura can give
        if (r.instability > 0) {
            float drained = AuraHelper.drainVis(level, matrix, VatRitual.VIS_REQUEST, false);
            int visDrawn = (int) (drained / VatRitual.VIS_REQUEST * 100.0F);
            float health = (self ? selfInfusionHealth : occ.getHealth()) - r.instability / 10.0F / (5 + visDrawn);
            if (health <= 0.0F) {
                killSubject(level);
                sync();
                return;
            }
            if (self) {
                selfInfusionHealth = health;
            } else {
                occ.setHealth(health);
            }
        }
        boolean demanded = false;
        for (Map.Entry<ResourceKey<IAspect>, Integer> e : r.aspects.entrySet()) {
            demanded |= tankAmount(e.getKey()) < e.getValue();
        }
        if (demanded) {
            // 3. essentia: a cycle with nothing arriving may add instability
            if (!r.playerRitual && !r.arrived && rand.nextInt(Math.max(1, 100 - r.recipeInstability * 3)) == 0) {
                r.instability = Math.min(VatRitual.MAX_INSTABILITY, r.instability + 1);
            }
            r.arrived = false;
        } else if (!r.remaining.isEmpty()) {
            pullItem(level, r, recipe, matrix, pedestals);
        }
        if (!demanded && r.remaining.isEmpty()) {
            if (r.playerRitual) {
                finishPlayerRitual(level, r, recipe);
            } else if (self) {
                finishSelfInfusion(level, (SelfInfusionRecipe) recipe);
            } else {
                finishInfusion(level, r, (CreatureInfusionRecipe) recipe, occ);
            }
            return;
        }
        if (!self) {
            occupantTag = saveEntity(occ);
        }
        sync();
    }

    /** One cycle of the item pull: stream from the first pedestal holding a wanted item, take it after six cycles. */
    private void pullItem(ServerLevel level, VatRitual r, RitualRecipe recipe, BlockPos matrix, List<BlockPos> pedestals) {
        for (BlockPos p : pedestals) {
            if (!(level.getBlockEntity(p) instanceof BlockEntityPedestal ped) || ped.getItem().isEmpty()) {
                continue;
            }
            ItemStack stack = ped.getItem();
            for (int idx : r.remaining) {
                if (!recipe.components().get(idx).test(stack)) {
                    continue;
                }
                if (r.itemCount == 0) {
                    r.itemCount = 5;
                    Vec3 from = Vec3.atCenterOf(p).add(0.0, 0.4, 0.0);
                    Vec3 to = Vec3.atCenterOf(worldPosition.below());
                    level.sendParticles(ParticleTypes.ENCHANT, from.x, from.y, from.z, 12, 0.15, 0.15, 0.15, 0.3);
                    level.sendParticles(ParticleTypes.PORTAL, to.x, to.y, to.z, 6, 0.3, 0.5, 0.3, 0.2);
                } else if (--r.itemCount < 1) {
                    ItemStack remainder = stack.getItem().hasCraftingRemainingItem(stack) ? stack.getItem().getCraftingRemainingItem(stack).copy() : ItemStack.EMPTY;
                    if (stack.getCount() > 1) {
                        ItemStack rest = stack.copyWithCount(stack.getCount() - 1);
                        ped.setItem(rest);
                    } else {
                        ped.setItem(remainder);
                    }
                    r.remaining.remove(Integer.valueOf(idx));
                    level.sendParticles(ParticleTypes.POOF, p.getX() + 0.5, p.getY() + 1.1, p.getZ() + 0.5, 6, 0.1, 0.1, 0.1, 0.02);
                }
                return;
            }
        }
    }

    private void finishInfusion(ServerLevel level, VatRitual r, CreatureInfusionRecipe recipe, LivingEntity occ) {
        if (recipe.species().isPresent()) {
            // H3: the occupant is replaced by the species (data, traits and costs kept), then pays the species' costs
            LivingEntity converted = dev.movingcastle.thaumichorizons.species.SpeciesConversion.convert(level, occ, recipe.species().get().output());
            if (converted != null) {
                occ = converted;
                occupantEntity = null;
            }
        }
        Holder<MobTrait> trait = TTMobTraits.registry().getHolder(ResourceKey.create(MobTrait.REGISTRY_KEY, recipe.trait())).orElse(null);
        if (trait != null) {
            MobTraits.add(occ, trait);
        }
        InfusionData d = InfusionData.of(occ).addCosts(r.aspects);
        if (recipe.trait().equals(InfusionTraits.INSTILLED_LOYALTY.getId())) {
            d = d.withOwner(r.starter);
        }
        InfusionData.set(occ, d);
        if (occ instanceof Mob mob) {
            mob.setPersistenceRequired();
        }
        occupantTag = saveEntity(occ);
        ritual = null;
        mode = MODE_CURATIVE;
        tank.clear();
        progress = 0;
        demandDirty = true;
        BlockPos p = worldPosition;
        level.sendParticles(ParticleTypes.ENCHANT, p.getX() + 0.5, p.getY() - 1.0, p.getZ() + 0.5, 40, 0.5, 0.8, 0.5, 0.5);
        level.playSound(null, p, TTSounds.WAND.get(), SoundSource.BLOCKS, 0.5F, 1.0F);
        sync();
    }

    /** The matrix was taken away: a running infusion cannot be aborted and kills the subject (original {@code killMe}). */
    public void matrixRemoved(ServerLevel level) {
        if (mode == MODE_INFUSION && ritual != null && ritual.playerRitual) {
            abortPlayerRitual();
        } else if (mode == MODE_INFUSION) {
            killSubject(level);
            sync();
        }
    }

    // ------------------------------------------------------------------ interaction

    public InteractionResult activate(ServerPlayer player, boolean direct) {
        if (!(level instanceof ServerLevel server)) {
            return InteractionResult.PASS;
        }
        BlockPos p = worldPosition;
        if (player.getUUID().equals(occupantPlayer)) {
            occupantPlayer = null;
            demandDirty = true;
            boolean beacon = server.getBlockState(p.above()).is(THBlocks.SOUL_BEACON.get());
            player.teleportTo(p.getX() + 0.5, p.getY() + (beacon ? 2.0 : 1.0), p.getZ() + 0.5);
            sync();
            return InteractionResult.SUCCESS;
        }
        if (mode == MODE_CURATIVE && direct && !hasOccupant() && player.getMainHandItem().isEmpty()) {
            occupantPlayer = player.getUUID();
            seated = player;
            occupantTag = null;
            occupantEntity = null;
            demandDirty = true;
            player.teleportTo(p.getX() + 0.5, p.getY() - 2.0, p.getZ() + 0.5);
            sync();
            return InteractionResult.SUCCESS;
        }
        boolean hasIncarnation = PlayerResearchAccess.of(player).hasCompleted(VatStructure.INCARNATION_VAT);
        player.openMenu(new SimpleMenuProvider((id, inventory, pl) -> new VatMenu(id, inventory, this, hasIncarnation),
                Component.translatable("block.thaumichorizons.vat")), buf -> {
            buf.writeBlockPos(p);
            buf.writeBoolean(hasIncarnation);
        });
        return InteractionResult.SUCCESS;
    }

    /** A critter jar in hand: a full one loads its creature, an empty one takes a non-player occupant out. */
    public boolean useJar(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        if (mode == MODE_STANDBY && isSoulJar(stack)) {
            return useSoulJar(player, hand, stack);
        }
        CustomData cd = stack.get(THDataComponents.CRITTER.get());
        if (cd != null) {
            CompoundTag t = cd.copyTag();
            if (mode != MODE_CURATIVE || hasOccupant() || t.getBoolean("th_soul")) {
                return false;
            }
            t.remove("th_name");
            t.remove("th_soul");
            ItemStack empty = stack.copyWithCount(1);
            empty.remove(THDataComponents.CRITTER.get());
            giveBack(player, hand, stack, empty);
            setOccupant(t);
            return true;
        }
        if (mode != MODE_CURATIVE || occupantTag == null || occupantPlayer != null) {
            return false;
        }
        CompoundTag t = occupantTag.copy();
        LivingEntity occ = occupant(level);
        t.putString("th_name", occ != null ? occ.getName().getString() : "");
        ItemStack full = stack.copyWithCount(1);
        full.set(THDataComponents.CRITTER.get(), CustomData.of(t));
        giveBack(player, hand, stack, full);
        occupantTag = null;
        occupantEntity = null;
        demandDirty = true;
        sync();
        return true;
    }

    private static void giveBack(ServerPlayer player, InteractionHand hand, ItemStack held, ItemStack result) {
        if (held.getCount() == 1) {
            player.setItemInHand(hand, result);
        } else {
            held.shrink(1);
            if (!player.getInventory().add(result)) {
                player.drop(result, false);
            }
        }
    }

    // ------------------------------------------------------------------ death and breaking

    /** The original {@code killSubject}: the occupant dies, a small explosion and flux spill from the vat. */
    public void killSubject(ServerLevel level) {
        boolean mob = (occupantPlayer == null && occupantTag != null) || (ritual != null && ritual.self);
        if (mob) {
            BlockPos p = worldPosition;
            level.explode(null, p.getX() + 0.5, p.getY() - 1.0, p.getZ() + 0.5, 0.5F, Level.ExplosionInteraction.NONE);
            RandomSource r = level.getRandom();
            for (int i = 0; i < 25; i++) {
                BlockPos at = p.offset(r.nextInt(17) - 8, r.nextInt(6) - 4, r.nextInt(17) - 8);
                if (level.getBlockState(at).isAir()) {
                    if (at.getY() < p.getY()) {
                        com.leclowndu93150.thaumaturge.content.taint.flux.PhysicalFlux.placeGoo(level, at, 8);
                    } else {
                        com.leclowndu93150.thaumaturge.content.taint.flux.PhysicalFlux.placeGas(level, at, 8);
                    }
                }
            }
        }
        occupantTag = null;
        occupantPlayer = null;
        occupantEntity = null;
        mode = MODE_CURATIVE;
        progress = 0;
        ritual = null;
        selfInfusionHealth = SELF_INFUSION_HEALTH;
        selfInfusions = new int[SELF_INFUSION_SLOTS];
        tank.clear();
        costs.clear();
        demand = new LinkedHashMap<>();
        settle = 0;
    }

    public void dropContents(ServerLevel level) {
        BlockPos p = worldPosition;
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (!inv.getItem(i).isEmpty()) {
                stacks.add(inv.getItem(i).copy());
            }
        }
        inv.clearContent();
        for (ItemStack s : stacks) {
            Containers.dropItemStack(level, p.getX() + 0.5, p.getY() + 1.5, p.getZ() + 0.5, s);
        }
    }

    // ------------------------------------------------------------------ gui data

    public ContainerData menuData() {
        return new ContainerData() {
            @Override
            public int get(int index) {
                LivingEntity occ = level == null ? null : occupant(level);
                if (selfShown() && index < 2) {
                    return Math.round((index == 0 ? selfInfusionHealth : SELF_INFUSION_HEALTH) * 10.0F);
                }
                if (selfShown() && index == 4) {
                    return selfMask();
                }
                return switch (index) {
                    case 0 -> occ == null ? -1 : Math.round(occ.getHealth() * 10.0F);
                    case 1 -> occ == null ? -1 : Math.round(occ.getMaxHealth() * 10.0F);
                    case 2 -> mode;
                    case 3 -> Math.min(progress, 32000);
                    default -> traitMask(occ);
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return 5;
            }
        };
    }

    /** The effigy is on show: standing by, or being self-infused (the original showed the strip when mode 4 or slot 0 was filled). */
    private boolean selfShown() {
        return mode == MODE_STANDBY || (mode == MODE_INFUSION && ritual != null && ritual.self);
    }

    /** Self-infusion icon strip: bit {@code id - 1} per stored infusion, and {@link #SELF_STRIP} to say which strip of the texture. */
    private int selfMask() {
        int mask = SELF_STRIP;
        for (int id : selfInfusions) {
            if (id > 0 && id <= 12) {
                mask |= 1 << (id - 1);
            }
        }
        return mask;
    }

    /** Menu data flag: the mask is self-infusions (texture row v=225), not creature traits (row v=209). */
    public static final int SELF_STRIP = 1 << 14;   // container data travels as a short

    /** Bit {@code i} set when the creature carries our infusion number {@code i + 1} (the screen's icon strip). */
    private static int traitMask(@Nullable LivingEntity occ) {
        int mask = 0;
        if (occ != null) {
            for (int i = 0; i < InfusionTraits.NAMES.size(); i++) {
                if (MobTraits.has(occ, InfusionTraits.key(InfusionTraits.NAMES.get(i)))) {
                    mask |= 1 << i;
                }
            }
        }
        return mask;
    }

    // ------------------------------------------------------------------ persistence and sync

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    private static ListTag saveMap(Map<ResourceKey<IAspect>, Integer> map) {
        ListTag list = new ListTag();
        map.forEach((k, v) -> {
            CompoundTag c = new CompoundTag();
            c.putString("aspect", k.location().toString());
            c.putInt("amount", v);
            list.add(c);
        });
        return list;
    }

    private static void loadMap(ListTag list, Map<ResourceKey<IAspect>, Integer> map) {
        map.clear();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(c.getString("aspect"));
            if (id != null && c.getInt("amount") > 0) {
                map.put(ResourceKey.create(IAspect.REGISTRY_KEY, id), c.getInt("amount"));
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Mode", mode);
        tag.putInt("Progress", progress);
        tag.putFloat("SelfInfusionHealth", selfInfusionHealth);
        tag.putIntArray("SelfInfusions", selfInfusions);
        if (occupantTag != null) {
            tag.put("Occupant", occupantTag.copy());
        }
        if (occupantPlayer != null) {
            tag.putUUID("OccupantPlayer", occupantPlayer);
        }
        tag.put("Tank", saveMap(tank));
        tag.put("Costs", saveMap(costs));
        if (ritual != null) {
            tag.put("Ritual", ritual.save());
        }
        tag.put("Sample", inv.getItem(0).saveOptional(registries));
        tag.put("Nutrients", inv.getItem(1).saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mode = tag.getInt("Mode");
        progress = tag.getInt("Progress");
        selfInfusionHealth = tag.contains("SelfInfusionHealth") ? tag.getFloat("SelfInfusionHealth") : SELF_INFUSION_HEALTH;
        selfInfusions = java.util.Arrays.copyOf(tag.getIntArray("SelfInfusions"), SELF_INFUSION_SLOTS);
        CompoundTag old = occupantTag;
        occupantTag = tag.contains("Occupant", Tag.TAG_COMPOUND) ? tag.getCompound("Occupant") : null;
        if (occupantTag == null || !occupantTag.equals(old)) {
            occupantEntity = null;
        }
        occupantPlayer = tag.hasUUID("OccupantPlayer") ? tag.getUUID("OccupantPlayer") : null;
        loadMap(tag.getList("Tank", Tag.TAG_COMPOUND), tank);
        loadMap(tag.getList("Costs", Tag.TAG_COMPOUND), costs);
        ritual = tag.contains("Ritual", Tag.TAG_COMPOUND) ? VatRitual.load(tag.getCompound("Ritual")) : null;
        // set silently: the listener would sync while loading
        inv.setItem(0, tag.contains("Sample", Tag.TAG_COMPOUND) ? ItemStack.parseOptional(registries, tag.getCompound("Sample")) : ItemStack.EMPTY);
        inv.setItem(1, tag.contains("Nutrients", Tag.TAG_COMPOUND) ? ItemStack.parseOptional(registries, tag.getCompound("Nutrients")) : ItemStack.EMPTY);
        demandDirty = true;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ------------------------------------------------------------------ item proxy (inlets, insert only)

    private final class Proxy implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inv.getItem(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            ItemStack existing = inv.getItem(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, stack)) {
                return stack;
            }
            int add = Math.min(stack.getCount(), stack.getMaxStackSize() - existing.getCount());
            if (add <= 0) {
                return stack;
            }
            if (!simulate) {
                if (existing.isEmpty()) {
                    inv.setItem(slot, stack.copyWithCount(add));
                } else {
                    existing.grow(add);
                    inv.setChanged();
                }
            }
            return add == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - add);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 ? isSample(stack) : slot == 1 && isNutrients(stack);
        }
    }
}
