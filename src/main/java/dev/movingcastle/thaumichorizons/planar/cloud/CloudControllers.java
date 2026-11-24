package dev.movingcastle.thaumichorizons.planar.cloud;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.EntityAspectOrb;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.golem.EntityPowderGolem;
import dev.movingcastle.thaumichorizons.golem.GolemMaterials;
import dev.movingcastle.thaumichorizons.golem.PowderGolems;
import dev.movingcastle.thaumichorizons.network.CloudColumnsPayload;
import dev.movingcastle.thaumichorizons.network.CloudRainPayload;
import dev.movingcastle.thaumichorizons.registry.THGolem;
import dev.movingcastle.thaumichorizons.registry.THPlanarBlocks;
import dev.movingcastle.thaumichorizons.tools.focus.Liquefaction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The server side of the planar clouds, with no block entity and no ticking block: each level keeps, per loaded chunk, the cloud blocks in it (found when
 * the chunk loads, when a cloud is placed or removed) and does nothing at all unless it holds clouds and the overworld rains (original: every cloud ticked
 * and sent a rain packet per call, facts 3.6 and quirk 6.11). The rain state is a level attachment, pushed to the clients of every dimension once per
 * overworld rain change, on joining and on changing dimension. While raining, each cloud, as the original:
 * <ul>
 * <li>every 10 ticks finds the block below its column (cached, synced to the clients that draw the rain) and works on it per kind: Plasma and Alloy melt,
 * Acid dissolves, the rest wet farmland, fill cauldrons, put out fire or lay snow;</li>
 * <li>every 5 ticks (original: every tick) sets the creatures below on fire, dissolves them or drowns Endermen, Blazes and Fire Bats, puts fire out and
 * turns cows below a Spore Cloud into mooshrooms;</li>
 * <li>drops, lightning, aspect orbs, experience or seeds on its timer ({@link CloudKind#dropTimer}), re-armed to {@code t/2 + nextInt(t/2)}.</li>
 * </ul>
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class CloudControllers {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ThaumicHorizons.MODID);
    /** Level scope: whether the overworld rains (server: last broadcast; client: last received). */
    public static final Supplier<AttachmentType<Boolean>> RAIN = ATTACHMENTS.register("cloud_rain", () -> AttachmentType.builder(() -> Boolean.FALSE).build());
    /** Level scope, server only: the clouds of every loaded chunk. */
    public static final Supplier<AttachmentType<LevelClouds>> REGISTRY = ATTACHMENTS.register("cloud_registry", () -> AttachmentType.builder(LevelClouds::new).build());
    /** Level scope, client only: the columns the server last sent per chunk. */
    public static final Supplier<AttachmentType<Map<Long, int[]>>> COLUMNS = ATTACHMENTS.register("cloud_columns", () -> AttachmentType.builder(() -> (Map<Long, int[]>) new HashMap<Long, int[]>()).build());

    private static final int UNSCANNED = -1;

    private CloudControllers() {
    }

    // ================================================================ state
    /** One cloud block. */
    public static final class Cloud {
        public final BlockPos pos;
        public final CloudKind kind;
        public int timer;
        /** Blocks from this cloud down to the first block (the original's howManyDown), -1 before the first scan. */
        public int down = UNSCANNED;
        final int phase;

        Cloud(BlockPos pos, CloudKind kind) {
            this.pos = pos;
            this.kind = kind;
            this.timer = CloudRules.initialTimer(kind);
            this.phase = Math.floorMod(pos.hashCode(), CloudRules.SCAN_INTERVAL);
        }
    }

    /** The clouds of one loaded chunk. */
    public static final class ChunkClouds {
        public final ChunkPos pos;
        public final List<Cloud> clouds = new ArrayList<>();
        final Map<Long, Cloud> byPos = new HashMap<>();
        boolean dirty = true;

        ChunkClouds(ChunkPos pos) {
            this.pos = pos;
        }
    }

    /** Everything a level knows about its clouds. */
    public static final class LevelClouds {
        public final Map<Long, ChunkClouds> chunks = new HashMap<>();
        boolean wasRaining;
        /** Liquefaction plan kind and flammability per block, so the recipe lookup is paid once per block type. */
        final Map<Block, Liquefaction.Kind> kinds = new HashMap<>();

        public int count() {
            int n = 0;
            for (ChunkClouds c : this.chunks.values()) {
                n += c.clouds.size();
            }
            return n;
        }
    }

    /** The registry of a level (created on first use). */
    public static LevelClouds of(ServerLevel level) {
        return level.getData(REGISTRY.get());
    }

    public static boolean raining(net.minecraft.world.level.Level level) {
        return level.getData(RAIN.get());
    }

    // ================================================================ registration
    public static void add(ServerLevel level, BlockPos pos, CloudKind kind) {
        LevelClouds lc = of(level);
        ChunkClouds cc = lc.chunks.computeIfAbsent(ChunkPos.asLong(pos), k -> new ChunkClouds(new ChunkPos(pos)));
        if (cc.byPos.containsKey(pos.asLong())) {
            return;
        }
        Cloud c = new Cloud(pos.immutable(), kind);
        cc.clouds.add(c);
        cc.byPos.put(pos.asLong(), c);
        cc.dirty = true;
    }

    public static void remove(ServerLevel level, BlockPos pos) {
        LevelClouds lc = level.getExistingDataOrNull(REGISTRY.get());
        if (lc == null) {
            return;
        }
        ChunkClouds cc = lc.chunks.get(ChunkPos.asLong(pos));
        if (cc == null) {
            return;
        }
        Cloud c = cc.byPos.remove(pos.asLong());
        if (c != null) {
            cc.clouds.remove(c);
            cc.dirty = true;
        }
    }

    /** The cloud at a position, or null (tests). */
    public static Cloud at(ServerLevel level, BlockPos pos) {
        LevelClouds lc = level.getExistingDataOrNull(REGISTRY.get());
        ChunkClouds cc = lc == null ? null : lc.chunks.get(ChunkPos.asLong(pos));
        return cc == null ? null : cc.byPos.get(pos.asLong());
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(s -> s.getBlock() instanceof CloudBlock)) {
                continue;
            }
            int y0 = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    for (int z = 0; z < 16; z++) {
                        if (section.getBlockState(x, y, z).getBlock() instanceof CloudBlock block) {
                            add(level, mp.set(chunk.getPos().getMinBlockX() + x, y0 + y, chunk.getPos().getMinBlockZ() + z), block.kind());
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelClouds lc = level.getExistingDataOrNull(REGISTRY.get());
            if (lc != null) {
                lc.chunks.remove(event.getChunk().getPos().toLong());
            }
        }
    }

    // ================================================================ rain state
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        boolean rain = overworld.isRaining();
        if (rain == overworld.getData(RAIN.get())) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            level.setData(RAIN.get(), rain);
            if (!level.players().isEmpty()) {
                PacketDistributor.sendToPlayersInDimension(level, new CloudRainPayload(rain));
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        sendRain(event.getEntity());
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        sendRain(event.getEntity());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        sendRain(event.getEntity());
    }

    private static void sendRain(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer sp) {
            PacketDistributor.sendToPlayer(sp, new CloudRainPayload(raining(sp.serverLevel())));
        }
    }

    @SubscribeEvent
    public static void onChunkWatch(ChunkWatchEvent.Sent event) {
        ServerLevel level = event.getLevel();
        if (!raining(level)) {
            return;
        }
        LevelClouds lc = level.getExistingDataOrNull(REGISTRY.get());
        ChunkClouds cc = lc == null ? null : lc.chunks.get(event.getPos().toLong());
        if (cc != null && !cc.clouds.isEmpty()) {
            PacketDistributor.sendToPlayer(event.getPlayer(), columns(cc));
        }
    }

    private static CloudColumnsPayload columns(ChunkClouds cc) {
        List<Integer> data = new ArrayList<>();
        for (Cloud c : cc.clouds) {
            if (c.down > 1) {
                data.add(CloudRules.pack(c.pos.getX() & 15, c.pos.getZ() & 15, c.pos.getY(), c.kind.meta(), c.down));
            }
        }
        return new CloudColumnsPayload(cc.pos.x, cc.pos.z, data);
    }

    // ================================================================ the tick
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            tickLevel(level);
        }
    }

    /** One tick of a level's clouds; false (and no work at all) when it holds none or it is not raining. */
    public static boolean tickLevel(ServerLevel level) {
        LevelClouds lc = level.getExistingDataOrNull(REGISTRY.get());
        if (lc == null || lc.chunks.isEmpty()) {
            return false; // no clouds here: nothing runs
        }
        if (!raining(level)) {
            lc.wasRaining = false;
            return false; // idle unless it rains
        }
        boolean started = !lc.wasRaining;
        lc.wasRaining = true;
        long now = level.getGameTime();
        Random rnd = new Random(now * 31 + level.dimension().location().hashCode());
        List<ChunkClouds> list = new ArrayList<>(lc.chunks.values());
        for (ChunkClouds cc : list) {
            if (!level.shouldTickBlocksAt(cc.pos.toLong())) {
                continue;
            }
            LevelChunk chunk = level.getChunkSource().getChunkNow(cc.pos.x, cc.pos.z);
            if (chunk == null) {
                continue;
            }
            tickChunk(level, lc, cc, chunk, now, rnd, started);
        }
        return true;
    }

    // ---- hooks for the pack test: one step of a registered cloud, whatever the clock says
    public static boolean scanNow(ServerLevel level, BlockPos cloud) {
        Cloud c = at(level, cloud);
        if (c == null) {
            return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(cloud.getX() >> 4, cloud.getZ() >> 4);
        scan(level, of(level), of(level).chunks.get(ChunkPos.asLong(cloud)), chunk, c, new BlockPos.MutableBlockPos(), new Random());
        return true;
    }

    public static boolean entitiesNow(ServerLevel level, BlockPos cloud) {
        Cloud c = at(level, cloud);
        if (c == null) {
            return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(cloud.getX() >> 4, cloud.getZ() >> 4);
        if (c.down < 0) {
            c.down = columnDown(chunk, c.pos, new BlockPos.MutableBlockPos());
        }
        entities(level, chunk, c, new Random());
        return true;
    }

    public static boolean dropNow(ServerLevel level, BlockPos cloud, Random rnd) {
        Cloud c = at(level, cloud);
        if (c == null) {
            return false;
        }
        LevelChunk chunk = level.getChunkSource().getChunkNow(cloud.getX() >> 4, cloud.getZ() >> 4);
        c.down = columnDown(chunk, c.pos, new BlockPos.MutableBlockPos());
        drop(level, chunk, c, rnd, new BlockPos.MutableBlockPos());
        return true;
    }

    private static void tickChunk(ServerLevel level, LevelClouds lc, ChunkClouds cc, LevelChunk chunk, long now, Random rnd, boolean started) {
        BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
        for (int i = 0; i < cc.clouds.size(); i++) {
            Cloud c = cc.clouds.get(i);
            if (c.down == UNSCANNED) {
                int d = columnDown(chunk, c.pos, mp);
                c.down = d;
                cc.dirty = true;
            }
            if ((now + c.phase) % CloudRules.SCAN_INTERVAL == 0) {
                if (!(chunk.getBlockState(c.pos).getBlock() instanceof CloudBlock)) {
                    // the block went without a removal callback (a structure reset, a world edit): forget it
                    cc.byPos.remove(c.pos.asLong());
                    cc.clouds.remove(i--);
                    cc.dirty = true;
                    continue;
                }
                scan(level, lc, cc, chunk, c, mp, rnd);
            }
            if ((now + c.phase) % CloudRules.ENTITY_INTERVAL == 0 && c.down > 1) {
                entities(level, chunk, c, rnd);
            }
            if (c.timer > 0 && --c.timer == 0) {
                c.timer = CloudRules.rearm(c.kind, rnd);
                drop(level, chunk, c, rnd, mp);
            }
        }
        if (cc.dirty || started) {
            cc.dirty = false;
            PacketDistributor.sendToPlayersTrackingChunk(level, cc.pos, columns(cc));
        }
    }

    // ---------------------------------------------------------------- the column below
    /** The distance from a cloud down to the first block below it that is not air or a replaceable plant (liquids count), at most 256. */
    public static int columnDown(LevelChunk chunk, BlockPos pos, BlockPos.MutableBlockPos mp) {
        int min = Math.max(chunk.getMinBuildHeight(), pos.getY() - CloudRules.MAX_DOWN);
        for (int y = pos.getY() - 1; y >= min; y--) {
            BlockState s = chunk.getBlockState(mp.set(pos.getX(), y, pos.getZ()));
            if (!s.isAir() && !(s.canBeReplaced() && s.getFluidState().isEmpty())) {
                return pos.getY() - y;
            }
        }
        return CloudRules.MAX_DOWN;
    }

    private static void scan(ServerLevel level, LevelClouds lc, ChunkClouds cc, LevelChunk chunk, Cloud c, BlockPos.MutableBlockPos mp, Random rnd) {
        int down = columnDown(chunk, c.pos, mp);
        if (down != c.down) {
            c.down = down;
            cc.dirty = true;
        }
        if (down >= CloudRules.MAX_DOWN) {
            return;
        }
        BlockPos hit = c.pos.below(down);
        BlockState state = chunk.getBlockState(hit);
        switch (c.kind) {
            case PLASMA, ALLOY -> applyMelt(level, lc, hit, state, CloudRules.plasma(planKind(level, lc, hit, state), state.isFlammable(level, hit, Direction.UP),
                    level.dimensionType().ultraWarm()), true);
            case ACID -> applyMelt(level, lc, hit, state, CloudRules.acid(planKind(level, lc, hit, state), state.isFlammable(level, hit, Direction.UP)), false);
            default -> wetOrSnow(level, c, hit, state);
        }
    }

    private static Liquefaction.Kind planKind(ServerLevel level, LevelClouds lc, BlockPos hit, BlockState state) {
        Liquefaction.Kind cached = lc.kinds.get(state.getBlock());
        if (cached == null) {
            cached = Liquefaction.plan(level, hit, state, false).kind();
            lc.kinds.put(state.getBlock(), cached);
        }
        return cached;
    }

    private static void applyMelt(ServerLevel level, LevelClouds lc, BlockPos hit, BlockState state, CloudRules.Melt melt, boolean plasma) {
        switch (melt) {
            case FIRE -> {
                level.setBlockAndUpdate(hit, BaseFireBlock.getState(level, hit));
                smoke(level, hit, ParticleTypes.FLAME);
            }
            case WATER -> level.setBlockAndUpdate(hit, Blocks.WATER.defaultBlockState());
            case DIRT -> level.setBlockAndUpdate(hit, Blocks.DIRT.defaultBlockState());
            case TNT -> {
                state.onCaughtFire(level, hit, null, null);
                level.removeBlock(hit, false);
            }
            case AIR -> {
                level.removeBlock(hit, false);
                smoke(level, hit, plasma ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE);
            }
            default -> {
            }
        }
    }

    private static void smoke(ServerLevel level, BlockPos pos, net.minecraft.core.particles.ParticleOptions type) {
        level.sendParticles(type, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
    }

    /** The default branch: wet farmland, put out fire above the target, fill a cauldron; in a cold biome snow on an opaque block with air above. */
    private static void wetOrSnow(ServerLevel level, Cloud c, BlockPos hit, BlockState state) {
        boolean cold = level.getBiome(c.pos).value().coldEnoughToSnow(c.pos);
        if (CloudRules.rains(cold)) {
            if (state.is(Blocks.FARMLAND) && state.getValue(FarmBlock.MOISTURE) != 7) {
                level.setBlockAndUpdate(hit, state.setValue(FarmBlock.MOISTURE, 7));
            } else if (level.getBlockState(hit.above()).is(Blocks.FIRE)) {
                level.removeBlock(hit.above(), false);
            } else if (state.is(Blocks.CAULDRON)) {
                level.setBlockAndUpdate(hit, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
            }
        } else if (state.isSolidRender(level, hit) && level.getBlockState(hit.above()).isAir()) {
            level.setBlockAndUpdate(hit.above(), Blocks.SNOW.defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- the creatures below
    private static void entities(ServerLevel level, LevelChunk chunk, Cloud c, Random rnd) {
        AABB box = new AABB(c.pos.getX(), c.pos.getY() - c.down, c.pos.getZ(), c.pos.getX() + 1, c.pos.getY(), c.pos.getZ() + 1);
        List<Entity> found = level.getEntities((Entity) null, box, e -> true);
        if (found.isEmpty()) {
            return;
        }
        boolean cold = c.kind != CloudKind.PLASMA && c.kind != CloudKind.ALLOY && c.kind != CloudKind.ACID && level.getBiome(c.pos).value().coldEnoughToSnow(c.pos);
        for (Entity e : found) {
            switch (c.kind) {
                case PLASMA, ALLOY -> e.igniteForSeconds(6.0F);
                case ACID -> e.hurt(level.damageSources().source(com.leclowndu93150.thaumaturge.api.damagesource.TTDamageTypes.DISSOLVE), 1.0F);
                default -> {
                    if (cold) {
                        continue;
                    }
                    if (e instanceof EnderMan || e instanceof Blaze || e.getType() == TTEntities.FIRE_BAT.get()) {
                        e.hurt(level.damageSources().drown(), 1.0F);
                    }
                    if (e.isOnFire()) {
                        e.clearFire();
                    }
                    if (c.kind == CloudKind.SPORE && e instanceof Cow cow && !(cow instanceof MushroomCow) && !cow.isRemoved()) {
                        float health = cow.getHealth();
                        MushroomCow shroom = cow.convertTo(EntityType.MOOSHROOM, true);
                        if (shroom != null) {
                            shroom.setHealth(Math.min(health, shroom.getMaxHealth()));
                            level.sendParticles(ParticleTypes.EXPLOSION, shroom.getX(), shroom.getY() + shroom.getBbHeight() / 2.0, shroom.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- drops
    private static void drop(ServerLevel level, LevelChunk chunk, Cloud c, Random rnd, BlockPos.MutableBlockPos mp) {
        switch (c.kind) {
            case THUNDER -> bolt(level, c, false);
            case ANIMUS -> bolt(level, c, true);
            case ALLOY -> item(level, c, new ItemStack(nugget(CloudRules.alloy(rnd.nextInt(75)))));
            case TUMOROUS -> item(level, c, new ItemStack(meat(CloudRules.tumorous(rnd.nextInt(10), rnd.nextInt(3)))));
            case VIS -> {
                ResourceKey<IAspect> aspect = primal(CloudRules.visPrimal(rnd.nextInt(6)));
                level.addFreshEntity(new EntityAspectOrb(level, c.pos.getX() + rnd.nextDouble(), c.pos.getY() + 0.5, c.pos.getZ() + rnd.nextDouble(), aspect, 1));
            }
            case GLYPH -> {
                int xp = CloudRules.glyphXp(rnd.nextInt(4));
                if (xp > 0) {
                    level.addFreshEntity(new ExperienceOrb(level, c.pos.getX() + rnd.nextDouble(), c.pos.getY() + 0.5, c.pos.getZ() + rnd.nextDouble(), xp));
                }
            }
            case SPORE -> spore(level, chunk, c, rnd, mp);
            default -> {
            }
        }
    }

    private static void item(ServerLevel level, Cloud c, ItemStack stack) {
        ItemEntity e = new ItemEntity(level, c.pos.getX() + level.random.nextDouble(), c.pos.getY() + 0.5, c.pos.getZ() + level.random.nextDouble(), stack);
        e.setInvulnerable(true);
        e.setDefaultPickUpDelay();
        level.addFreshEntity(e);
    }

    private static void bolt(ServerLevel level, Cloud c, boolean animate) {
        int down = c.down < 0 ? 0 : c.down;
        if (down < 2) {
            return;
        }
        level.addFreshEntity(CloudBolt.create(level, c.pos.getX() + 0.5, c.pos.getY() - down + 1, c.pos.getZ() + 0.5, down - 1, animate));
    }

    /** The nugget of an alloy roll: gold and iron are vanilla, quicksilver Thaumaturge's, the others the first of {@code c:nuggets/<metal>}; iron when none. */
    public static Item nugget(CloudRules.Nugget n) {
        return switch (n) {
            case GOLD -> Items.GOLD_NUGGET;
            case IRON -> Items.IRON_NUGGET;
            case QUICKSILVER -> TTItems.NUGGET_QUICKSILVER.get();
            default -> BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets/" + n.name().toLowerCase())))
                    .flatMap(set -> set.stream().findFirst()).map(Holder::value).orElse(Items.IRON_NUGGET);
        };
    }

    /** The meat of a tumorous roll. */
    public static Item meat(CloudRules.Meat m) {
        return switch (m) {
            case BEEF -> Items.BEEF;
            case PORKCHOP -> Items.PORKCHOP;
            case CHICKEN -> Items.CHICKEN;
            case COD -> Items.COD;
            case SALMON -> Items.SALMON;
            case TROPICAL_FISH -> Items.TROPICAL_FISH;
            case UNIDENTIFIABLE -> THPlanarBlocks.UNIDENTIFIABLE_MEAT.get();
        };
    }

    private static ResourceKey<IAspect> primal(String name) {
        return switch (name) {
            case "ignis" -> TTAspects.IGNIS;
            case "ordo" -> TTAspects.ORDO;
            case "perditio" -> TTAspects.PERDITIO;
            case "aer" -> TTAspects.AER;
            case "terra" -> TTAspects.TERRA;
            default -> TTAspects.AQUA;
        };
    }

    // ---------------------------------------------------------------- spores
    private static void spore(ServerLevel level, LevelChunk chunk, Cloud c, Random rnd, BlockPos.MutableBlockPos mp) {
        int down = columnDown(chunk, c.pos, mp);
        if (down >= CloudRules.MAX_DOWN) {
            return;
        }
        BlockPos hit = c.pos.below(down);
        BlockPos above = hit.above();
        if (!level.getBlockState(above).isAir()) {
            return;
        }
        BlockState below = level.getBlockState(hit);
        String category = CloudRules.sporeCategory(BuiltInRegistries.BLOCK.getKey(below.getBlock()).toString());
        if (category.isEmpty()) {
            return;
        }
        CloudRules.Plant plant = CloudRules.spore(category, rnd);
        if (plant == null) {
            return;
        }
        Block block = plantBlock(plant.block());
        if (block == null) {
            return;
        }
        BlockPos target = plant.replaceBelow() ? hit : above;
        BlockState st = block.defaultBlockState();
        if (!plant.replaceBelow() && !st.canSurvive(level, target)) {
            return;
        }
        level.setBlockAndUpdate(target, st);
    }

    /** A spore table name to a block: {@code tt:} names are Thaumaturge's own plants. */
    public static Block plantBlock(String name) {
        return switch (name) {
            case "tt:greatwood_sapling" -> TTBlocks.SAPLING_GREATWOOD.get();
            case "tt:silverwood_sapling" -> TTBlocks.SAPLING_SILVERWOOD.get();
            case "tt:shimmerleaf" -> TTBlocks.PLANT_SHIMMERLEAF.get();
            case "tt:cinderpearl" -> TTBlocks.PLANT_CINDERPEARL.get();
            case "tt:vishroom" -> TTBlocks.PLANT_VISHROOM.get();
            default -> BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(name)).orElse(null);
        };
    }

    // ---------------------------------------------------------------- animus
    /**
     * The animating bolt's strike (original {@code EntityLightningBoltFinite} animate branch): the block it ends on, if it is one a golem can be made from,
     * becomes a berserk masterless powder golem for 60 seconds, homed within 32 blocks, with a wand sound. Returns whether a golem was made.
     */
    public static boolean animate(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!GolemMaterials.valid(level, pos, state)) {
            return false;
        }
        EntityPowderGolem golem = THGolem.POWDER_GOLEM.get().create(level);
        golem.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        golem.setup(state, PowderGolems.POWDER_TICKS, true, false, false, null);
        level.destroyBlock(pos, false);
        golem.restrictTo(pos, 32);
        level.addFreshEntity(golem);
        level.playSound(null, pos, TTSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        return true;
    }
}
