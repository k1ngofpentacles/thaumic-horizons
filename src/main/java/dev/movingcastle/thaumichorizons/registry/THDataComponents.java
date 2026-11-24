package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THDataComponents {
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ThaumicHorizons.MODID);

    /**
     * A creature carried by an item: the shared contract of blood samples (syringes), critter jars and the Vat.
     * Holds the entity's full save data ({@code Entity.saveWithoutId} plus {@code "id"} = entity type id), with
     * inventories, armour and saddles stripped as the original did; creature-infusion traits travel inside it.
     * Optional keys: {@code "th_name"} (display name, the original's critterName/jarredCritterName) and
     * {@code "th_soul"} (boolean, H2 soul jars).
     */
    public static final Supplier<DataComponentType<CustomData>> CRITTER = COMPONENTS.register("critter",
        () -> DataComponentType.<CustomData>builder().persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC).build());

    /** The aspect a wisp essence holds (amount always 1; the stack count is the quantity). Own type, so the host's crystal rules never see it. */
    public static final Supplier<DataComponentType<com.leclowndu93150.thaumaturge.api.aspect.AspectInstance>> WISP_ASPECT = COMPONENTS.register("wisp_aspect",
        () -> DataComponentType.<com.leclowndu93150.thaumaturge.api.aspect.AspectInstance>builder()
            .persistent(com.leclowndu93150.thaumaturge.api.aspect.AspectInstance.CODEC)
            .networkSynchronized(com.leclowndu93150.thaumaturge.api.aspect.AspectInstance.STREAM_CODEC).build());

    /** The plane an imprinted Planar Keystone opens (id, name, colour); absent on a blank keystone. */
    public static final Supplier<DataComponentType<dev.movingcastle.thaumichorizons.planar.gate.PlaneKey>> PLANE_KEY = COMPONENTS.register("plane_key",
        () -> DataComponentType.<dev.movingcastle.thaumichorizons.planar.gate.PlaneKey>builder()
            .persistent(dev.movingcastle.thaumichorizons.planar.gate.PlaneKey.CODEC)
            .networkSynchronized(dev.movingcastle.thaumichorizons.planar.gate.PlaneKey.STREAM_CODEC).build());

    private THDataComponents() {
    }
}
