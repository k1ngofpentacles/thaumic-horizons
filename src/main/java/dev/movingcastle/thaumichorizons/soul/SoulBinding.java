package dev.movingcastle.thaumichorizons.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The beacon a player has bound (original: {@code soulBeacon}, {@code soulBeaconCoords}, {@code soulBeaconDim} in the entity data bag). */
public record SoulBinding(Optional<GlobalPos> beacon) {
    public static final SoulBinding NONE = new SoulBinding(Optional.empty());
    public static final Codec<SoulBinding> CODEC = RecordCodecBuilder.create(i -> i.group(
            GlobalPos.CODEC.optionalFieldOf("beacon").forGetter(SoulBinding::beacon)).apply(i, SoulBinding::new));

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ThaumicHorizons.MODID);
    public static final Supplier<AttachmentType<SoulBinding>> ATTACHMENT = ATTACHMENTS.register("soul_binding",
            () -> AttachmentType.builder(() -> NONE).serialize(CODEC).copyOnDeath().build());

    public static SoulBinding of(Player player) {
        return player.getData(ATTACHMENT);
    }

    public static void set(Player player, GlobalPos pos) {
        player.setData(ATTACHMENT, new SoulBinding(Optional.of(pos)));
    }

    public static void clear(Player player) {
        player.setData(ATTACHMENT, NONE);
    }
}
