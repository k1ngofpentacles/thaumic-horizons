package dev.movingcastle.thaumichorizons;

import dev.movingcastle.thaumichorizons.vat.CreatureInfusionRecipe;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * What other mods (Thaumic Concilium's Golem Bydlo and Protobody, original {@code ThaumicHorizons.classBanList} and
 * {@code critterRecipes}) can use from the vat's creature infusion, in code or by datapack:
 * <ul>
 *   <li>Ban a creature: {@link #banEntityType}, {@link #banPredicate}, or list the type in the entity type tag
 *       {@code thaumichorizons:creature_infusion_banned} (the datapack form).</li>
 *   <li>Add a creature infusion: {@link #registerCreatureInfusion} with a recipe built in code, or a datapack recipe of type
 *       {@code thaumichorizons:creature_infusion} (the vat reads both).</li>
 * </ul>
 * Register during mod setup ({@code FMLCommonSetupEvent}, enqueueWork); the lists are thread-safe to read.
 */
public final class ThaumicHorizonsApi {
    public static final TagKey<EntityType<?>> BANNED = TagKey.create(Registries.ENTITY_TYPE, ThaumicHorizons.id("creature_infusion_banned"));

    private static final Set<EntityType<?>> BANNED_TYPES = Collections.synchronizedSet(new LinkedHashSet<>());
    private static final List<Predicate<LivingEntity>> BANNED_PREDICATES = new java.util.concurrent.CopyOnWriteArrayList<>();
    private static final Map<ResourceLocation, CreatureInfusionRecipe> RECIPES = Collections.synchronizedMap(new LinkedHashMap<>());

    private ThaumicHorizonsApi() {
    }

    /** Refuse creatures of this exact type (original: the class, and since decision J2, also its subclasses: use {@link #banPredicate} for those). */
    public static void banEntityType(EntityType<?> type) {
        BANNED_TYPES.add(type);
    }

    /** Refuse every creature the predicate accepts (for example {@code e -> e instanceof MyBaseMob}). */
    public static void banPredicate(Predicate<LivingEntity> predicate) {
        BANNED_PREDICATES.add(predicate);
    }

    public static void unbanPredicate(Predicate<LivingEntity> predicate) {
        BANNED_PREDICATES.remove(predicate);
    }

    public static boolean isBanned(LivingEntity entity) {
        if (BANNED_TYPES.contains(entity.getType()) || entity.getType().is(BANNED)) {
            return true;
        }
        for (Predicate<LivingEntity> p : BANNED_PREDICATES) {
            if (p.test(entity)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Register a creature infusion from code under a unique id (the recipe's name in a ritual save). A datapack recipe with the same id
     * wins. Re-registering an id replaces the earlier recipe.
     */
    public static void registerCreatureInfusion(ResourceLocation id, CreatureInfusionRecipe recipe) {
        RECIPES.put(id, recipe);
    }

    /** Test hook: forget a code-registered recipe or ban. */
    public static void unregisterCreatureInfusion(ResourceLocation id) {
        RECIPES.remove(id);
    }

    public static void unbanEntityType(EntityType<?> type) {
        BANNED_TYPES.remove(type);
    }

    /** Every creature infusion the vat knows: datapack recipes, then the code-registered ones whose id no datapack recipe uses. */
    public static List<RecipeHolder<CreatureInfusionRecipe>> allInfusions(ServerLevel level) {
        List<RecipeHolder<CreatureInfusionRecipe>> out = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(dev.movingcastle.thaumichorizons.registry.THInfusion.CREATURE_INFUSION_TYPE.get()));
        Set<ResourceLocation> have = new LinkedHashSet<>();
        out.forEach(h -> have.add(h.id()));
        synchronized (RECIPES) {
            RECIPES.forEach((id, r) -> {
                if (!have.contains(id)) {
                    out.add(new RecipeHolder<>(id, r));
                }
            });
        }
        return out;
    }

    @Nullable
    public static CreatureInfusionRecipe infusion(ServerLevel level, ResourceLocation id) {
        var holder = level.getRecipeManager().byKey(id);
        if (holder.isPresent() && holder.get().value() instanceof CreatureInfusionRecipe r) {
            return r;
        }
        return RECIPES.get(id);
    }
}
