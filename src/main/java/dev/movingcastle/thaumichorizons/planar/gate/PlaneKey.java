package dev.movingcastle.thaumichorizons.planar.gate;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneRecord;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What an imprinted Planar Keystone carries (data component {@code thaumichorizons:plane_key}): the plane's id (1-based; a blank keystone has no
 * component, so the original's "plane 0 can never be keyed" bug is gone) and the plane's name and colour copied at imprint time, so a remote
 * multiplayer client can show the tooltip and tint without any static list (the original read server-only statics).
 */
public record PlaneKey(int planeId, String name, int colour) {
    public static final Codec<PlaneKey> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("plane").forGetter(PlaneKey::planeId),
            Codec.STRING.fieldOf("name").forGetter(PlaneKey::name),
            Codec.INT.fieldOf("colour").forGetter(PlaneKey::colour)).apply(i, PlaneKey::new));
    public static final StreamCodec<ByteBuf, PlaneKey> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PlaneKey::planeId, ByteBufCodecs.STRING_UTF8, PlaneKey::name, ByteBufCodecs.INT, PlaneKey::colour, PlaneKey::new);

    public static PlaneKey of(PlaneRecord record) {
        return new PlaneKey(record.id(), record.name(), record.colour());
    }

    /** The tint colour with full alpha. */
    public int argb() {
        return 0xFF000000 | this.colour;
    }
}
