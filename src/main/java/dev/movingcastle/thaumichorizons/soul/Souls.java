package dev.movingcastle.thaumichorizons.soul;

import dev.movingcastle.thaumichorizons.jar.Jars;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import dev.movingcastle.thaumichorizons.registry.THItems;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** Soul jars: the critter jar item with {@code th_soul} true and, from the Soulforge, a {@code villagerType} (profession id). */
public final class Souls {
    public static final String VILLAGER_TYPE = "villagerType";

    private Souls() {
    }

    /** A soul jar; {@code profession} null gives the bare soul of a Lost Soul (the vat makes a farmer of it). */
    public static ItemStack soulJar(@Nullable ResourceLocation profession) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(Jars.SOUL, true);
        if (profession != null) {
            tag.putString(VILLAGER_TYPE, profession.toString());
        }
        ItemStack stack = new ItemStack(THItems.SOUL_JAR.get());
        stack.set(THDataComponents.CRITTER.get(), CustomData.of(tag));
        return stack;
    }

    /** Professions a forged soul can hold: every registered one but none and nitwit (original: 5 vanilla plus every modded one). */
    public static List<ResourceLocation> professions() {
        List<ResourceLocation> out = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.VILLAGER_PROFESSION.keySet()) {
            if (!id.equals(BuiltInRegistries.VILLAGER_PROFESSION.getKey(VillagerProfession.NONE))
                    && !id.equals(BuiltInRegistries.VILLAGER_PROFESSION.getKey(VillagerProfession.NITWIT))) {
                out.add(id);
            }
        }
        return out;
    }

    public static ResourceLocation randomProfession(RandomSource random) {
        List<ResourceLocation> all = professions();
        return all.get(random.nextInt(all.size()));
    }

    /** "Farmer" and the like, as the villager screen names them. */
    public static Component professionName(ResourceLocation id) {
        String ns = id.getNamespace().equals("minecraft") ? "minecraft" : id.getNamespace();
        return Component.translatable("entity." + ns + ".villager." + id.getPath());
    }
}
