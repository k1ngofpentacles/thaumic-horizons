package dev.movingcastle.thaumichorizons.item;

import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Shared syringe logic: the original's pointed-entity ray ({@code ItemFocusContainment.getPointedEntity}) and blood sampling. */
public final class SyringeUtil {
    /** Original reach of the empty syringe. */
    public static final double REACH = 1.5;
    /** Save-data keys removed from a sample (original: Items, ArmorItem, SaddleItem, ChestedHorse; here the 1.21 names too). */
    private static final String[] STRIPPED = {"Items", "ArmorItems", "HandItems", "ArmorDropChances", "HandDropChances", "SaddleItem",
            "body_armor_item", "body_armor_drop_chance", "ChestedHorse", "Inventory", "Passengers", "UUID", "Leash", "leash"};

    private SyringeUtil() {
    }

    /**
     * The nearest pickable entity along the look ray within {@code range}, as the original found it: bounding boxes inflated by 0.8,
     * a clear line from the eyes to the entity, an entity containing the eye point counts at distance 0.
     */
    @Nullable
    public static Entity pointedEntity(Level level, Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.x * range, look.y * range, look.z * range);
        AABB search = player.getBoundingBox().expandTowards(look.x * range, look.y * range, look.z * range).inflate(1.1);
        Entity best = null;
        double bestDistance = 0.0;
        for (Entity entity : level.getEntities(player, search)) {
            if (!entity.isPickable()) {
                continue;
            }
            Vec3 target = new Vec3(entity.getX(), entity.getEyeY(), entity.getZ());
            if (level.clip(new ClipContext(eye, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
                continue;
            }
            AABB box = entity.getBoundingBox().inflate(Math.max(0.8F, entity.getPickRadius()));
            if (box.contains(eye)) {
                if (best == null || bestDistance > 0.0) {
                    best = entity;
                    bestDistance = 0.0;
                }
                continue;
            }
            Optional<Vec3> hit = box.clip(eye, end);
            if (hit.isPresent()) {
                double d = eye.distanceTo(hit.get());
                if (best == null || d < bestDistance) {
                    best = entity;
                    bestDistance = d;
                }
            }
        }
        return best;
    }

    /**
     * Original rule ({@code ItemSyringeEmpty:49-90}, design J7): a non-undead, non-villager mob of the creature, ambient or water
     * creature category gives a blood sample. Players are not sampled (they give the user's own blood).
     */
    public static boolean sampleable(Entity entity) {
        if (!(entity instanceof Mob) || entity instanceof Npc || entity.getType().is(EntityTypeTags.UNDEAD)) {
            return false;
        }
        MobCategory category = entity.getType().getCategory();
        return category == MobCategory.CREATURE || category == MobCategory.AMBIENT || category == MobCategory.WATER_CREATURE
                || category == MobCategory.UNDERGROUND_WATER_CREATURE || category == MobCategory.WATER_AMBIENT;
    }

    /** A Blood Sample item holding the entity's save data (inventories stripped) under {@link THDataComponents#CRITTER}. */
    public static ItemStack makeSample(LivingEntity entity, net.minecraft.world.item.Item sampleItem) {
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        for (String key : STRIPPED) {
            tag.remove(key);
        }
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
        tag.putString("th_name", entity.getName().getString());
        ItemStack stack = new ItemStack(sampleItem);
        stack.set(THDataComponents.CRITTER.get(), CustomData.of(tag));
        return stack;
    }

    /** Effects of an injection and a tint, as the potion contents the stack carries. */
    public static List<net.minecraft.world.effect.MobEffectInstance> effects(ItemStack stack) {
        var contents = stack.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS);
        return contents == null ? List.of() : contents.customEffects();
    }
}
