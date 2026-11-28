package dev.movingcastle.thaumichorizons.planar;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The planar rift (original {@code TileVortex}, an oversized hungry node). It grows for {@link PlanarMath#GROWN} ticks, eats the devices
 * around it, then is <b>hungry</b> (pulls, damages, devours blocks, collapses when its count passes 2400) until six Vortex Attenuator
 * beams hold it <b>stable</b> (the void-craft station and, from H7-2, the seed of a pocket plane). Stable work runs every 10 ticks.
 */
public final class RiftBlockEntity extends BlockEntity {
    /** The dimension that holds the pocket planes (H7-2); a rift inside it never eats or collapses. */
    public static final ResourceKey<Level> POCKET = ResourceKey.create(Registries.DIMENSION,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("thaumichorizons", "pocket_plane"));
    public static final int STABLE_INTERVAL = 10;
    /** Ticks after a load before hunger acts (attenuators re-register their beams on their first scan). */
    public static final int SETTLE = 40;
    /** Blocks scanned around a rift that eats its devices: the 5x5x5 cube. */
    public static final int EAT_RADIUS = 2;

    private AspectList aspects = AspectList.EMPTY;
    private final List<ItemStack> items = new ArrayList<>();
    private int count;
    private boolean ate;
    private boolean collapsing;
    private boolean createdDimension;
    private int planeId;
    private final Set<BlockPos> beamers = new HashSet<>();
    private int settle = SETTLE;

    // client only
    public int visualCount;
    public int clientBeams;
    public boolean clientCollapsing;
    public float spin;

    public RiftBlockEntity(BlockPos pos, BlockState state) {
        super(THPlanar.RIFT_BE.get(), pos, state);
    }

    public boolean isCheat() {
        return this.getBlockState().getBlock() instanceof RiftBlock rift && rift.isCheat();
    }

    // ---------------------------------------------------------------- state
    public AspectList aspects() {
        return this.aspects;
    }

    public void setAspects(AspectList list) {
        this.aspects = list;
        this.setChanged();
        this.sync();
    }

    public int count() {
        return this.count;
    }

    public void setCount(int count) {
        this.count = count;
    }

    public boolean isCollapsing() {
        return this.collapsing;
    }

    public boolean hasAte() {
        return this.ate;
    }

    public boolean createdDimension() {
        return this.createdDimension;
    }

    public void setCreatedDimension(boolean created) {
        this.createdDimension = created;
        this.setChanged();
    }

    /** The plane this rift made (1-based), 0 when none; the walk-through of {@link dev.movingcastle.thaumichorizons.planar.plane.PlaneTransfer} uses it. */
    public int planeId() {
        return this.planeId;
    }

    public void setPlaneId(int id) {
        this.planeId = id;
        this.setChanged();
    }

    public int beams() {
        return this.beamers.size();
    }

    /** Stable = held by six beams, or a creative rift (never hungry). */
    public boolean isStable() {
        return this.isCheat() || this.beams() >= PlanarMath.HOLD_BEAMS;
    }

    public List<ItemStack> items() {
        return this.items;
    }

    /** Stores a void-craft product to be taken out with the wand. */
    public void store(ItemStack stack) {
        this.items.add(stack);
        this.setChanged();
    }

    /** The wand click: the first stored stack pops out at the rift. Returns whether anything popped. */
    public boolean popItem(ServerLevel level) {
        if (this.items.isEmpty()) {
            return false;
        }
        ItemStack stack = this.items.remove(0);
        Vec3 c = Vec3.atCenterOf(this.worldPosition);
        ItemEntity e = new ItemEntity(level, c.x, c.y, c.z, stack);
        e.setDeltaMovement(0.0, 0.1, 0.0);
        level.addFreshEntity(e);
        this.setChanged();
        return true;
    }

    // ---------------------------------------------------------------- attenuator beams
    public boolean addBeamer(BlockPos attenuator) {
        boolean added = this.beamers.add(attenuator);
        if (added) {
            this.sync();
        }
        return added;
    }

    public boolean removeBeamer(BlockPos attenuator) {
        boolean removed = this.beamers.remove(attenuator);
        if (removed) {
            this.sync();
        }
        return removed;
    }

    // ---------------------------------------------------------------- ticking
    @Override
    public void onLoad() {
        super.onLoad();
        this.settle = SETTLE;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RiftBlockEntity be) {
        if (level instanceof ServerLevel server) {
            be.tickServer(server, pos);
        }
    }

    /** One server tick. Growth, hunger and collapse are per tick (a rift lives seconds in that state); a stable rift works every 10 ticks. */
    public void tickServer(ServerLevel level, BlockPos pos) {
        this.tick(level, pos, level.getGameTime(), true);
    }

    /** For tests: how many ticks hunger still waits after a load. */
    public void setSettle(int ticks) {
        this.settle = ticks;
    }

    public int settle() {
        return this.settle;
    }

    /** The tick with the clock and the block devouring made explicit (tests drive it on a fixed game time and without breaking blocks). */
    public void tick(ServerLevel level, BlockPos pos, long time, boolean destructive) {
        if (this.settle > 0) {
            this.settle--;
        }
        if (this.collapsing) {
            this.count++;
            if (this.count > PlanarMath.COLLAPSE_TICKS) {
                this.finishCollapse(level, pos);
            }
            return;
        }
        if (this.count < PlanarMath.GROWN) {
            this.count++;
            if (this.count == PlanarMath.GROWN) {
                this.sync();
            }
            return;
        }
        boolean pocket = level.dimension().equals(POCKET);
        boolean cheat = this.isCheat();
        if (!this.ate) {
            this.ate = true;
            if (!cheat && !pocket) {
                this.eatDevices(level, pos);
            }
            this.setChanged();
        }
        boolean stable = this.isStable() || pocket;
        if (!stable && this.settle <= 0) {
            this.hungry(level, pos, destructive);
            this.count += PlanarMath.hungerStep(this.beams());
            if (PlanarMath.collapses(this.count)) {
                this.startCollapse(level, pos);
                return;
            }
        } else if (stable && time % STABLE_INTERVAL == 0 && !this.createdDimension && !pocket) {
            VoidCraft.dispatch(level, pos, this);
        }
        if (destructive && (pocket || (this.createdDimension && this.planeId > 0))) {
            dev.movingcastle.thaumichorizons.planar.plane.PlaneTransfer.touch(level, pos, pocket, this.planeId);
        }
        if (time % 60 == 0) {
            level.playSound(null, pos, THPlanar.VORTEX_HUM.get(), SoundSource.BLOCKS, stable ? 0.6F : 1.0F, stable ? 0.9F : 1.1F);
        }
    }

    /** The fixed identity the rift breaks blocks as when it asks claim and protection mods for leave (launch audit D3). */
    public static final java.util.UUID RIFT_PLAYER_ID = java.util.UUID.fromString("5b0f2a4e-7c1d-4e8a-9a36-3d1c0e5f7a11");
    private static final com.mojang.authlib.GameProfile RIFT_PROFILE = new com.mojang.authlib.GameProfile(RIFT_PLAYER_ID, "[Hungry Rift]");

    /**
     * Whether the hungry rift may eat this block. With {@link RiftConfig#unrestrictedEating()} on: always (the original). Otherwise never an
     * unbreakable block, and only when a block-break event posted for a rift fake player is not cancelled (claims, protection mods).
     */
    public static boolean mayEat(ServerLevel level, BlockPos p, BlockState state) {
        if (RiftConfig.unrestrictedEating()) {
            return true;
        }
        if (state.getDestroySpeed(level, p) < 0.0F) {
            return false;
        }
        net.neoforged.neoforge.common.util.FakePlayer player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level, RIFT_PROFILE);
        net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event = new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(level, p, state, player);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return !event.isCanceled();
    }

    /**
     * Sets to air every block of the 5x5x5 cube around the rift except itself (the original's "ate devices"; no drops). Unless
     * {@link RiftConfig#unrestrictedEating()} is on, unbreakable blocks and blocks a claim vetoes are spared. Returns how many.
     */
    public int eatDevices(ServerLevel level, BlockPos pos) {
        int eaten = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-EAT_RADIUS, -EAT_RADIUS, -EAT_RADIUS), pos.offset(EAT_RADIUS, EAT_RADIUS, EAT_RADIUS))) {
            if (p.equals(pos)) {
                continue;
            }
            BlockState s = level.getBlockState(p);
            if (s.isAir() || !mayEat(level, p, s)) {
                continue;
            }
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            eaten++;
            level.sendParticles(ParticleTypes.PORTAL, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.4);
        }
        return eaten;
    }

    /** The hungry node behaviour: pull everything within 15 blocks, hurt what touches the core, devour blocks. */
    private void hungry(ServerLevel level, BlockPos pos, boolean destructive) {
        int beams = this.beams();
        Vec3 c = Vec3.atCenterOf(pos);
        double m = PlanarMath.pullMultiplier(beams);
        AABB box = new AABB(pos).inflate(PlanarMath.PULL_RANGE);
        for (Entity e : level.getEntities((Entity) null, box, ent -> !(ent instanceof Player p) || (!p.isCreative() && !p.isSpectator()))) {
            if (e instanceof RiftMarker marker && marker.ignoredByRift()) {
                continue;
            }
            Vec3 d = c.subtract(e.position().add(0.0, e.getBbHeight() / 2.0, 0.0));
            double dist = d.length();
            if (dist < 1.0E-4 || dist >= PlanarMath.PULL_RANGE) {
                continue;
            }
            double v = PlanarMath.pullStrength(dist);
            e.setDeltaMovement(e.getDeltaMovement().add(d.x / dist * v * 0.15 * m, d.y / dist * v * 0.25 * m, d.z / dist * v * 0.15 * m));
            if (e instanceof ServerPlayer) {
                e.hurtMarked = true;
            }
            if (dist * dist < 2.0) {
                if (e instanceof FallingBlockEntity) {
                    e.discard();
                } else if (e instanceof LivingEntity living) {
                    living.hurt(level.damageSources().fellOutOfWorld(), PlanarMath.contactDamage(beams));
                }
            }
        }
        int oneIn = PlanarMath.eatOneIn(beams);
        for (int i = 0; i < 3; i++) {
            if (destructive && (oneIn == 1 || level.random.nextInt(oneIn) == 0)) {
                this.eatAlongRay(level, pos, c);
            }
        }
    }

    /** One devouring attempt: a random point within 16 blocks (kept under the surface height), the first block on the line to it is broken with drops if soft. */
    private void eatAlongRay(ServerLevel level, BlockPos pos, Vec3 from) {
        int x = pos.getX() + level.random.nextInt(33) - 16;
        int y = pos.getY() + level.random.nextInt(33) - 16;
        int z = pos.getZ() + level.random.nextInt(33) - 16;
        y = Math.max(level.getMinBuildHeight(), Math.min(y, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)));
        if (!level.isLoaded(new BlockPos(x, y, z))) {
            return;
        }
        Vec3 to = new Vec3(x + 0.5, y + 0.5, z + 0.5);
        BlockPos hit = BlockGetter.traverseBlocks(from, to, (Object) null, (ctx, p) -> {
            if (p.equals(pos)) {
                return null;
            }
            if (!level.isLoaded(p)) {
                return p.immutable(); // stop the ray at an unloaded chunk (never force-load); screened out below
            }
            BlockState s = level.getBlockState(p);
            return s.isAir() ? null : p.immutable();
        }, ctx -> null);
        if (hit == null || !level.isLoaded(hit)) {
            return;
        }
        BlockState hitState = level.getBlockState(hit);
        float hardness = hitState.getDestroySpeed(level, hit);
        if (hardness >= 0.0F && hardness < 10.0F && mayEat(level, hit, hitState)) {
            level.destroyBlock(hit, true);
        }
    }

    public void startCollapse(ServerLevel level, BlockPos pos) {
        this.collapsing = true;
        this.count = 0;
        this.sync();
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.6F, 1.6F);
    }

    private void finishCollapse(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.4, 0.4, 0.4, 0.0);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 60, 0.5, 0.5, 0.5, 0.3);
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0F, 0.8F);
        // H7-2 (design): the plane's exit vortex is permanent and stays; a player inside finds the origin gone and is sent to their respawn point
        // (PlaneTransfer.leave). The original removed the exit vortex here and stranded anyone inside.
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    /** Client tick: the core grows, a hungry rift draws portal particles in (only while the rift is not a held, grown one). */
    public static void clientTick(Level level, BlockPos pos, BlockState state, RiftBlockEntity be) {
        be.spin += 1.0F;
        if (be.clientCollapsing) {
            be.visualCount++;
        } else if (be.visualCount < PlanarMath.GROWN) {
            be.visualCount++;
        }
        boolean cheat = be.isCheat();
        if (!cheat && !be.clientCollapsing && be.visualCount >= PlanarMath.GROWN && be.clientBeams < PlanarMath.HOLD_BEAMS) {
            for (int i = 0; i < 3; i++) {
                double dx = level.random.nextGaussian() * 6.0;
                double dy = level.random.nextGaussian() * 6.0;
                double dz = level.random.nextGaussian() * 6.0;
                level.addParticle(ParticleTypes.PORTAL, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, dx, dy, dz);
            }
        }
    }

    /** Entities the hunger must ignore (no pull, no contact damage): the voidling of H7-5 (deliberate; the original pulled everything but creative players). */
    public interface RiftMarker {
        boolean ignoredByRift();
    }

    // ---------------------------------------------------------------- sync and save
    private void sync() {
        if (this.level != null && !this.level.isClientSide()) {
            this.setChanged();
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Count", this.count);
        tag.putBoolean("Ate", this.ate);
        tag.putBoolean("Collapsing", this.collapsing);
        tag.putBoolean("CreatedDimension", this.createdDimension);
        tag.putInt("PlaneId", this.planeId);
        AspectList.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.aspects).result().ifPresent(t -> tag.put("Aspects", t));
        ListTag list = new ListTag();
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                list.add(stack.save(registries));
            }
        }
        tag.put("Items", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.count = tag.getInt("Count");
        this.ate = tag.getBoolean("Ate");
        this.collapsing = tag.getBoolean("Collapsing");
        this.createdDimension = tag.getBoolean("CreatedDimension");
        this.planeId = tag.getInt("PlaneId");
        this.aspects = AspectList.EMPTY;
        Tag a = tag.get("Aspects");
        if (a != null) {
            this.aspects = AspectList.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), a).result().orElse(AspectList.EMPTY);
        }
        this.items.clear();
        for (Tag t : tag.getList("Items", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, t).ifPresent(s -> {
                if (!s.isEmpty()) {
                    this.items.add(s);
                }
            });
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Count", this.count);
        tag.putInt("Beams", this.beams());
        tag.putBoolean("Collapsing", this.collapsing);
        AspectList.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.aspects).result().ifPresent(t -> tag.put("Aspects", t));
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        this.count = tag.getInt("Count");
        this.clientBeams = tag.getInt("Beams");
        this.clientCollapsing = tag.getBoolean("Collapsing");
        this.visualCount = Math.max(this.visualCount, Math.min(this.count, PlanarMath.GROWN));
        if (this.clientCollapsing) {
            this.visualCount = Math.max(this.visualCount, PlanarMath.GROWN);
        }
        Tag a = tag.get("Aspects");
        if (a != null) {
            this.aspects = AspectList.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), a).result().orElse(AspectList.EMPTY);
        }
    }

    /** Total vis the rift holds (for the plane radius of H7-2 and the QA tooltip). */
    public int totalVis() {
        int sum = 0;
        for (AspectInstance e : this.aspects.entries()) {
            sum += e.amount();
        }
        return sum;
    }
}
