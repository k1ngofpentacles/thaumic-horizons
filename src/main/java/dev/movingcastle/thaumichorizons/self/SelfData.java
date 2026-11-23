package dev.movingcastle.thaumichorizons.self;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a player carries of their self-infusions (original extended property {@code CreatureInfusion}: {@code PlayerInfusions[12]},
 * the three tumor counters and the two toggles). {@code ids} is always twelve long, zero for a free slot. The toggles keep the
 * original's sense: {@code true} means the ability is switched OFF ({@code climbOff} = original {@code toggleClimb}, {@code invisibleOff}
 * = original {@code toggleInvisible}). A NeoForge attachment: saved with the player, not copied by death (an ordinary death clears
 * the infusions by design), synced to the client by {@code SelfSyncPayload}.
 */
public record SelfData(List<Integer> ids, int tumorWarp, int tumorWarpTemp, int tumorWarpPermanent, boolean climbOff, boolean invisibleOff) {
    public static final int SLOTS = 12;
    /** Port names of ids 1..10 (recipes, display items and lang use them). */
    public static final List<String> NAMES = List.of("quicksilver", "morphic", "awakened_blood", "diamondflesh", "silverwood_heart",
            "synthskin", "amphibious", "warped_tumor", "spider_climb", "chameleon_skin");
    public static final SelfData EMPTY = new SelfData(zeros(), 0, 0, 0, false, false);

    public static final Codec<SelfData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.listOf().optionalFieldOf("infusions", zeros()).forGetter(SelfData::ids),
            Codec.INT.optionalFieldOf("tumorWarp", 0).forGetter(SelfData::tumorWarp),
            Codec.INT.optionalFieldOf("tumorWarpTemp", 0).forGetter(SelfData::tumorWarpTemp),
            Codec.INT.optionalFieldOf("tumorWarpPermanent", 0).forGetter(SelfData::tumorWarpPermanent),
            Codec.BOOL.optionalFieldOf("climbOff", false).forGetter(SelfData::climbOff),
            Codec.BOOL.optionalFieldOf("invisibleOff", false).forGetter(SelfData::invisibleOff)).apply(i, SelfData::new));

    /** The client's copy: infusions and toggles only (the tumor counters stay on the server). */
    public static final StreamCodec<RegistryFriendlyByteBuf, SelfData> SYNC_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()), SelfData::ids,
            ByteBufCodecs.BOOL, SelfData::climbOff,
            ByteBufCodecs.BOOL, SelfData::invisibleOff,
            (ids, climb, invisible) -> new SelfData(ids, 0, 0, 0, climb, invisible));

    public SelfData {
        List<Integer> padded = new ArrayList<>(ids);
        while (padded.size() < SLOTS) {
            padded.add(0);
        }
        ids = Collections.unmodifiableList(padded.subList(0, SLOTS));
    }

    private static List<Integer> zeros() {
        return Collections.nCopies(SLOTS, 0);
    }

    public boolean has(int id) {
        return id != 0 && ids.contains(id);
    }

    /** Whether any infusion is held (allocation-free, for the per-tick check). */
    public boolean any() {
        for (int i = 0; i < ids.size(); i++) {
            if (ids.get(i) != 0) {
                return true;
            }
        }
        return false;
    }

    public boolean isEmpty() {
        return ids.stream().allMatch(i -> i == 0) && tumorWarp == 0 && tumorWarpTemp == 0 && tumorWarpPermanent == 0 && !climbOff && !invisibleOff;
    }

    /** The id in the first free slot; this when all twelve are full. */
    public SelfData with(int id) {
        List<Integer> next = new ArrayList<>(ids);
        int slot = next.indexOf(0);
        if (slot < 0) {
            return this;
        }
        next.set(slot, id);
        return new SelfData(next, tumorWarp, tumorWarpTemp, tumorWarpPermanent, climbOff, invisibleOff);
    }

    public SelfData withIds(int[] stored) {
        List<Integer> next = new ArrayList<>();
        for (int i : stored) {
            next.add(i);
        }
        return new SelfData(next, tumorWarp, tumorWarpTemp, tumorWarpPermanent, climbOff, invisibleOff);
    }

    public SelfData withTumor(int sticky, int temp, int permanent) {
        return new SelfData(ids, sticky, temp, permanent, climbOff, invisibleOff);
    }

    public SelfData withToggles(boolean climbOff, boolean invisibleOff) {
        return new SelfData(ids, tumorWarp, tumorWarpTemp, tumorWarpPermanent, climbOff, invisibleOff);
    }

    /** Original {@code resetPlayerInfusions}: the array and the three tumor counters go to zero; the toggles stay. */
    public SelfData reset() {
        return new SelfData(zeros(), 0, 0, 0, climbOff, invisibleOff);
    }
}
