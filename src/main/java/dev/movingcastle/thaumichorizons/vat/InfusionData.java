package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumichorizons.registry.THInfusion;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * What an infused creature carries besides its Thaumaturge mob traits (original {@code EntityInfusionProperties}): the
 * accumulated infusion costs (aspect to units; incarnation demands them again for a clone), the owner and the sitting flag of
 * Instilled Loyalty, and the Runic Hide charge ({@code -1} = not started). A NeoForge attachment, so it serialises with the
 * entity and therefore travels inside any CRITTER data a syringe sample or a jar copies.
 */
public record InfusionData(Map<ResourceLocation, Integer> costs, Optional<UUID> owner, boolean sitting, int runic) {
    public static final InfusionData EMPTY = new InfusionData(Map.of(), Optional.empty(), false, -1);

    public static final Codec<InfusionData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).optionalFieldOf("costs", Map.of()).forGetter(InfusionData::costs),
            UUIDUtil.CODEC.optionalFieldOf("owner").forGetter(InfusionData::owner),
            Codec.BOOL.optionalFieldOf("sitting", false).forGetter(InfusionData::sitting),
            Codec.INT.optionalFieldOf("runic", -1).forGetter(InfusionData::runic)).apply(i, InfusionData::new));

    /** The attachment's key inside an entity's saved data. */
    public static final String NBT_ATTACHMENTS = "neoforge:attachments";
    public static final String NBT_KEY = "thaumichorizons:infusion";

    public boolean isEmpty() {
        return costs.isEmpty() && owner.isEmpty() && !sitting && runic < 0;
    }

    public InfusionData withCosts(Map<ResourceLocation, Integer> c) {
        return new InfusionData(Map.copyOf(c), owner, sitting, runic);
    }

    public InfusionData withOwner(@Nullable UUID uuid) {
        return new InfusionData(costs, Optional.ofNullable(uuid), sitting, runic);
    }

    public InfusionData withSitting(boolean s) {
        return new InfusionData(costs, owner, s, runic);
    }

    public InfusionData withRunic(int r) {
        return new InfusionData(costs, owner, sitting, r);
    }

    /** These costs plus {@code more} (aspects of one more infusion). */
    public InfusionData addCosts(Map<ResourceKey<IAspect>, Integer> more) {
        Map<ResourceLocation, Integer> merged = new LinkedHashMap<>(costs);
        more.forEach((k, v) -> merged.merge(k.location(), v, Integer::sum));
        return withCosts(merged);
    }

    public static InfusionData of(LivingEntity e) {
        return e.getData(THInfusion.INFUSION);
    }

    public static void set(LivingEntity e, InfusionData d) {
        e.setData(THInfusion.INFUSION, d);
    }

    /** The costs as aspect keys. */
    public Map<ResourceKey<IAspect>, Integer> costKeys() {
        Map<ResourceKey<IAspect>, Integer> out = new LinkedHashMap<>();
        costs.forEach((k, v) -> out.put(ResourceKey.create(IAspect.REGISTRY_KEY, k), v));
        return out;
    }

    /**
     * Read the infusion costs out of saved entity data (a CRITTER component's tag): from the attachment compound, or, as a
     * fallback, from a top-level {@code "th_costs"} list of {aspect, amount} (the contract H1-3 first assumed).
     */
    public static Map<ResourceKey<IAspect>, Integer> readCosts(CompoundTag entityData) {
        Map<ResourceKey<IAspect>, Integer> out = new LinkedHashMap<>();
        if (entityData.contains(NBT_ATTACHMENTS, Tag.TAG_COMPOUND)) {
            CompoundTag att = entityData.getCompound(NBT_ATTACHMENTS);
            if (att.contains(NBT_KEY, Tag.TAG_COMPOUND)) {
                CompoundTag c = att.getCompound(NBT_KEY).getCompound("costs");
                for (String k : c.getAllKeys()) {
                    ResourceLocation id = ResourceLocation.tryParse(k);
                    int n = c.getInt(k);
                    if (id != null && n > 0) {
                        out.merge(ResourceKey.create(IAspect.REGISTRY_KEY, id), n, Integer::sum);
                    }
                }
            }
        }
        if (out.isEmpty()) {
            VatBlockEntity.readCosts(entityData, out);
        }
        return out;
    }
}
