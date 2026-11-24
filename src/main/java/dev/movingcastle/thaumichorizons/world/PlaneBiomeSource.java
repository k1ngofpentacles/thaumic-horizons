package dev.movingcastle.thaumichorizons.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneData;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneMath;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneRecord;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

/**
 * Biomes of the pocket dimension: the biome of the plane whose cell holds the position (decided by the plane's profile, see
 * {@link PlaneMath#biome}), the first palette biome elsewhere. The palette is a codec field so the datapack owns the biome list.
 */
public final class PlaneBiomeSource extends BiomeSource {
    public static final MapCodec<PlaneBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.LIST_CODEC.fieldOf("palette").forGetter(s -> s.palette)).apply(i, PlaneBiomeSource::new));

    private final HolderSet<Biome> palette;

    public PlaneBiomeSource(HolderSet<Biome> palette) {
        this.palette = palette;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return this.palette.stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        int blockZ = qz * 4 + 2;
        PlaneData data = PlaneData.current();
        if (data != null) {
            PlaneRecord rec = data.get(PlaneRecord.idAtZ(blockZ));
            if (rec != null) {
                Holder<Biome> h = this.byId(dev.movingcastle.thaumichorizons.planar.plane.PlanePlan.of(rec).biome);
                if (h != null) {
                    return h;
                }
            }
        }
        Holder<Biome> fallback = this.byId("minecraft:the_void");
        return fallback != null ? fallback : this.palette.get(0);
    }

    private Holder<Biome> byId(String id) {
        ResourceLocation rl = ResourceLocation.parse(id);
        for (Holder<Biome> h : this.palette) {
            if (h.unwrapKey().map(k -> k.location().equals(rl)).orElse(false)) {
                return h;
            }
        }
        return null;
    }

    /** True when the palette holds this biome id (tests). */
    public boolean hasBiome(String id) {
        return this.byId(id) != null;
    }
}
