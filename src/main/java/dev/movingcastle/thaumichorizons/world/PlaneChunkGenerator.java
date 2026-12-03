package dev.movingcastle.thaumichorizons.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneData;
import dev.movingcastle.thaumichorizons.planar.plane.PlanePlan;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneRecord;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep.Carving;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * The pocket dimension's generator (the shape of the host's Outer Lands generator): every chunk asks the plane that owns it to paint itself
 * ({@link PlanePlan#paint}), chunks outside every plane stay void, and creature points are spawned when their chunk generates. Planes are planned
 * lazily from the records in {@link PlaneData}; a chunk with no record stays empty. Nothing here ticks.
 */
public final class PlaneChunkGenerator extends ChunkGenerator {
    public static final MapCodec<PlaneChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.LIST_CODEC.fieldOf("palette").forGetter(g -> g.palette)).apply(i, PlaneChunkGenerator::new));

    private final HolderSet<Biome> palette;

    public PlaneChunkGenerator(HolderSet<Biome> palette) {
        super(new PlaneBiomeSource(palette));
        this.palette = palette;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** The record whose plane could own this chunk, or null (no server data yet, or no such plane). */
    private static PlaneRecord recordFor(ChunkPos pos) {
        PlaneData data = PlaneData.current();
        return data == null ? null : data.get(PlaneRecord.idAtZ(pos.getMinBlockZ() + 8));
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunk) {
        PlaneRecord rec = recordFor(chunk.getPos());
        if (rec != null) {
            PlanePlan.of(rec).paint(chunk);
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structureManager, RandomState randomState, ChunkAccess chunk) {
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structureManager) {
    }

    @Override
    public void createStructures(RegistryAccess registryAccess, ChunkGeneratorStructureState state, StructureManager structureManager, ChunkAccess centerChunk,
            StructureTemplateManager templateManager) {
    }

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structureManager, ChunkAccess centerChunk) {
    }

    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState randomState, BiomeManager biomeManager, StructureManager structureManager,
            ChunkAccess chunk, Carving step) {
    }

    /** Spawns the plan's creature points that lie in this chunk (the original spawned them while drawing; capped at 100 per plane). */
    @Override
    public void spawnOriginalMobs(WorldGenRegion region) {
        ChunkPos pos = region.getCenter();
        PlaneRecord rec = recordFor(pos);
        if (rec == null) {
            return;
        }
        spawnChunkCreatures(PlanePlan.of(rec), pos, region.getLevel(), region.getRandom(), region::addFreshEntity);
    }

    /** The plan's creature points that lie in this chunk, made and handed to {@code adder} (shared by the generator and the repair of a chunk painted late). */
    public static void spawnChunkCreatures(PlanePlan plan, ChunkPos pos, net.minecraft.server.level.ServerLevel level,
            net.minecraft.util.RandomSource random, java.util.function.Consumer<net.minecraft.world.entity.Entity> adder) {
        if (!plan.touches(pos)) {
            return;
        }
        for (PlanePlan.Spawn s : plan.spawns()) {
            if ((s.x() >> 4) != pos.x || (s.z() >> 4) != pos.z) {
                continue;
            }
            EntityType<?> type = entityType(s.kind());
            if (type == null) {
                continue;
            }
            if (type.create(level) instanceof Mob mob) {
                if (mob instanceof net.minecraft.world.entity.monster.Slime slime) {
                    // the original's slime constructor drew the size 1, 2 or 4; 1.21 only does that in finalizeSpawn
                    slime.setSize(1 << random.nextInt(3), true);
                }
                mob.moveTo(s.x() + 0.5, s.y(), s.z() + 0.5, 0.0F, 0.0F);
                mob.setPersistenceRequired();
                adder.accept(mob);
            }
        }
    }

    /** The dimension has no natural spawning (the original had none); the creatures are the plan's own points. */
    @Override
    public net.minecraft.util.random.WeightedRandomList<net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData> getMobsAt(
            net.minecraft.core.Holder<Biome> biome, StructureManager structureManager, net.minecraft.world.entity.MobCategory category, BlockPos pos) {
        return net.minecraft.util.random.WeightedRandomList.create();
    }

    /** The entity type of a spawn kind, or null when the kind is not available yet. */
    public static EntityType<?> entityType(String kind) {
        String id = switch (kind) {
            case "taintacle", "taint_spore_swarmer" -> "thaumaturge:" + kind;
            case "mercurial_slime", "meat_slime" -> "thaumichorizons:" + kind;
            default -> "minecraft:" + kind;
        };
        return id == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id)).orElse(null);
    }

    @Override
    public int getBaseHeight(int x, int z, Types type, LevelHeightAccessor heightAccessor, RandomState randomState) {
        return PlanePlan.Y;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor heightAccessor, RandomState randomState) {
        return new NoiseColumn(0, new BlockState[0]);
    }

    @Override
    public void addDebugScreenInfo(List<String> result, RandomState randomState, BlockPos feetPos) {
        PlaneRecord rec = recordFor(new ChunkPos(feetPos));
        result.add(rec == null ? "Pocket plane: none here" : "Pocket plane " + rec.id() + " \"" + rec.name() + "\" R" + rec.radius());
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public int getGenDepth() {
        return 256;
    }

    @Override
    public int getSeaLevel() {
        return 0;
    }
}
