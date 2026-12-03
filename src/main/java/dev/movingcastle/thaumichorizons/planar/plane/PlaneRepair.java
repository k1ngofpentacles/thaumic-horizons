package dev.movingcastle.thaumichorizons.planar.plane;

import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.world.PlaneChunkGenerator;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Heals pocket chunks that generated before their plane existed (lq-260). A chunk of the plane's cell loaded or generated while the plane had no record
 * is saved empty for good; here every loaded chunk that the plan reaches and that holds only air is queued, then painted a couple per tick on the
 * server thread. Nothing runs while the queue is empty.
 */
public final class PlaneRepair {
    public static final int PER_TICK = 2;
    /** Packed chunk positions waiting for a paint (pocket level only). Concurrent: the load event may come off the main thread. */
    private static final Set<Long> PENDING = ConcurrentHashMap.newKeySet();

    private PlaneRepair() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlaneRepair::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(PlaneRepair::onTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> PENDING.clear());
    }

    /** The chunk lies where the record's plane reaches and holds only air: it was generated before the plane. */
    public static boolean needsPaint(@Nullable PlaneRecord rec, ChunkAccess chunk) {
        if (rec == null || !PlanePlan.of(rec).reaches(chunk.getPos())) {
            return false;
        }
        for (LevelChunkSection s : chunk.getSections()) {
            if (!s.hasOnlyAir()) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static PlaneRecord recordAt(MinecraftServer server, ChunkPos pos) {
        PlaneData data = PlaneData.current();
        if (data == null && server.isSameThread()) {
            data = PlaneData.get(server);
        }
        return data == null ? null : data.get(PlaneRecord.idAtZ(pos.getMinBlockZ() + 8));
    }

    private static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !level.dimension().equals(RiftBlockEntity.POCKET) || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        if (needsPaint(recordAt(level.getServer(), chunk.getPos()), chunk)) {
            PENDING.add(chunk.getPos().toLong());
        }
    }

    /** A plane was just recorded: queue the loaded chunks it reaches (unloaded ones heal on their next load). */
    public static void planeCreated(@Nullable ServerLevel pocket, PlaneRecord rec) {
        if (pocket == null) {
            return;
        }
        PlanePlan plan = PlanePlan.of(rec);
        int r = plan.radius;
        for (int cx = Math.floorDiv(-r, 16); cx <= Math.floorDiv(r, 16); cx++) {
            for (int cz = Math.floorDiv(plan.cz - r, 16); cz <= Math.floorDiv(plan.cz + r, 16); cz++) {
                ChunkPos pos = new ChunkPos(cx, cz);
                if (!plan.reaches(pos)) {
                    continue;
                }
                LevelChunk chunk = pocket.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null && needsPaint(rec, chunk)) {
                    PENDING.add(pos.toLong());
                }
            }
        }
    }

    private static void onTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) {
            return;
        }
        ServerLevel level = event.getServer().getLevel(RiftBlockEntity.POCKET);
        if (level == null) {
            PENDING.clear();
            return;
        }
        Iterator<Long> it = PENDING.iterator();
        for (int n = 0; n < PER_TICK && it.hasNext(); n++) {
            ChunkPos pos = new ChunkPos(it.next());
            it.remove();
            LevelChunk chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk == null) {
                continue;
            }
            PlaneRecord rec = recordAt(level.getServer(), pos);
            if (needsPaint(rec, chunk)) {
                repairChunk(level, chunk, rec);
            }
        }
    }

    /**
     * Paints one live chunk of a plane the way generation would have: the plan paints a fresh ProtoChunk of the same position and height, and its blocks
     * are copied into the live chunk's own sections with {@code LevelChunkSection.setBlockState} (no neighbour updates, no {@code onPlace}, so no falling-block
     * or fluid ticks: generation never did that either). The sections keep their biomes. Then block entities, sky light sources and heightmaps are made as
     * generation does, the light engine is told of the new sections, and the chunk is resent. Works on any level (the pending set and the event filter are the
     * only pocket-specific parts).
     */
    public static void repairChunk(ServerLevel level, LevelChunk chunk, PlaneRecord rec) {
        PlanePlan plan = PlanePlan.of(rec);
        ProtoChunk proto = new ProtoChunk(chunk.getPos(), UpgradeData.EMPTY, chunk, level.registryAccess().registryOrThrow(Registries.BIOME), null);
        plan.paint(proto);
        LevelChunkSection[] from = proto.getSections();
        LevelChunkSection[] to = chunk.getSections();
        boolean painted = false;
        for (int i = 0; i < from.length && i < to.length; i++) {
            LevelChunkSection src = from[i];
            if (src.hasOnlyAir()) {
                continue;
            }
            painted = true;
            LevelChunkSection dst = to[i];
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState state = src.getBlockState(x, y, z);
                        if (!state.isAir()) {
                            dst.setBlockState(x, y, z, state, false);
                        }
                    }
                }
            }
        }
        if (!painted) {
            return;
        }
        // block entities the paint made (the exit vortex): the same call the LevelChunk constructor makes for a ProtoChunk's (LevelChunk.java:129-131)
        for (BlockEntity be : proto.getBlockEntities().values()) {
            chunk.setBlockEntity(be);
        }
        chunk.initializeLightSources();
        Heightmap.primeHeightmaps(chunk, ChunkStatus.FINAL_HEIGHTMAPS);
        chunk.setUnsaved(true);
        ThreadedLevelLightEngine light = level.getChunkSource().getLightEngine();
        light.initializeLight(chunk, true).thenCompose(c -> light.lightChunk(c, false)).thenRun(() -> level.getServer().execute(() -> {
            ChunkPos pos = chunk.getPos();
            ClientboundLevelChunkWithLightPacket packet = new ClientboundLevelChunkWithLightPacket(chunk, light, null, null);
            for (ServerPlayer p : level.getChunkSource().chunkMap.getPlayers(pos, false)) {
                p.connection.send(packet);
            }
        }));
        PlaneChunkGenerator.spawnChunkCreatures(plan, chunk.getPos(), level, level.getRandom(), level::addFreshEntity);
    }
}
