package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.entity.IncubatedEgg;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumicHorizons.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<IncubatedEgg>> INCUBATED_EGG = ENTITY_TYPES.register("incubated_egg",
            () -> EntityType.Builder.<IncubatedEgg>of(IncubatedEgg::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4)
                    .updateInterval(10).build("incubated_egg"));

    /** Original id 30, tracked 64/3. */
    public static final DeferredHolder<EntityType<?>, EntityType<dev.movingcastle.thaumichorizons.entity.LostSoul>> LOST_SOUL = ENTITY_TYPES.register("lost_soul",
            () -> EntityType.Builder.<dev.movingcastle.thaumichorizons.entity.LostSoul>of(dev.movingcastle.thaumichorizons.entity.LostSoul::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F).clientTrackingRange(4).updateInterval(3).build("lost_soul"));

    private THEntities() {
    }
}
