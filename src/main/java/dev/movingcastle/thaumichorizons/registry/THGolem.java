package dev.movingcastle.thaumichorizons.registry;

import com.leclowndu93150.thaumaturge.content.golem.EntityThaumaturgeGolem;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.golem.AnimatedGolemItem;
import dev.movingcastle.thaumichorizons.golem.AnimationEffect;
import dev.movingcastle.thaumichorizons.golem.EntityPowderGolem;
import dev.movingcastle.thaumichorizons.golem.GolemConfig;
import dev.movingcastle.thaumichorizons.golem.GolemPowderItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * H2 cycle 2 (lane C): the Animation Powder golem. Own registers, wired by one line in {@code ThaumicHorizons} ({@link #register});
 * the creative tab entry arrives through {@link BuildCreativeModeTabContentsEvent}, so {@code THItems}/{@code THEntities}/
 * {@code THCreativeTabs} stay untouched.
 */
public final class THGolem {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ThaumicHorizons.MODID);
    public static final DeferredRegister<SpellBehaviorType<?>> BEHAVIORS = DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY, ThaumicHorizons.MODID);

    /** Original item id {@code golemPowder}. */
    public static final DeferredItem<Item> GOLEM_POWDER = ITEMS.register("golem_powder", () -> new GolemPowderItem(new Item.Properties()));
    /** Original {@code golemPlacer}: a permanent golem packed up. Not in the creative tab (as the original). */
    public static final DeferredItem<Item> ANIMATED_GOLEM = ITEMS.register("animated_golem", () -> new AnimatedGolemItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> GOLEM_DATA = COMPONENTS.register("powder_golem",
            () -> DataComponentType.<CustomData>builder().persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC).build());

    public static final DeferredHolder<EntityType<?>, EntityType<EntityPowderGolem>> POWDER_GOLEM = ENTITIES.register("powder_golem",
            () -> EntityType.Builder.<EntityPowderGolem>of(EntityPowderGolem::new, MobCategory.MISC).sized(0.4F, 0.9F).eyeHeight(0.7F)
                    .clientTrackingRange(8).updateInterval(3).build("powder_golem"));

    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<AnimationEffect>> ANIMATION = BEHAVIORS.register("animation",
            () -> new SpellBehaviorType<>(SpellPartKind.EFFECT, AnimationEffect.CODEC));

    private THGolem() {
    }

    /** The one wiring line: {@code THGolem.register(modBus, container)}. */
    public static void register(IEventBus modBus, ModContainer container) {
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        COMPONENTS.register(modBus);
        BEHAVIORS.register(modBus);
        modBus.addListener(THGolem::attributes);
        modBus.addListener(THGolem::tab);
        container.registerConfig(ModConfig.Type.COMMON, GolemConfig.SPEC, "thaumichorizons-golem.toml");
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(POWDER_GOLEM.get(), EntityThaumaturgeGolem.createAttributes().build());
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(GOLEM_POWDER.get());
        }
    }
}
