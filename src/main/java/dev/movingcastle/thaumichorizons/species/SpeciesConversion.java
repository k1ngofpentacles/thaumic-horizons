package dev.movingcastle.thaumichorizons.species;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import org.jetbrains.annotations.Nullable;

/**
 * The species output rule (original {@code copyLocationAndAnglesFrom} + {@code copyDataFrom(old, true)}, then
 * {@code resetStats} for an {@code IEntityInfusedStats}): a fresh entity of the output type built from the occupant's own saved
 * data, so health, age, name, saddle, traits (a Thaumaturge attachment) and infusion costs all carry over.
 *
 * <p>The original's one weakness (the NBT round trip overwrites attribute base values the new class set) is handled once, here:
 * an attribute whose saved base was still the old type's default takes the new type's default (a Sheeder made from a sheep gets
 * a spider's health), while a base the creature changed itself, and every modifier (traits), is kept.
 */
public final class SpeciesConversion {
    private SpeciesConversion() {
    }

    /** The occupant as an entity of {@code output}, or null when the type is unknown or not living. Not added to any level. */
    @Nullable
    public static LivingEntity convert(ServerLevel level, LivingEntity old, ResourceLocation output) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(output).orElse(null);
        if (type == null) {
            return null;
        }
        CompoundTag tag = new CompoundTag();
        old.save(tag);
        tag.putString("id", output.toString());
        tag.remove("Passengers");
        Entity made = EntityType.create(tag, level).orElse(null);
        if (!(made instanceof LivingEntity living)) {
            return null;
        }
        rebaseAttributes(old, living);
        if (living instanceof InfusedStats stats) {
            stats.resetStats();
        }
        UndeadHorses.applyBonus(living);
        rebaseHealth(old, living);
        return living;
    }

    @SuppressWarnings("unchecked")
    private static void rebaseAttributes(LivingEntity old, LivingEntity made) {
        AttributeSupplier oldDefaults = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) old.getType());
        AttributeSupplier newDefaults = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) made.getType());
        for (Holder<Attribute> attribute : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
            AttributeInstance instance = made.getAttribute(attribute);
            if (instance == null || !oldDefaults.hasAttribute(attribute) || !newDefaults.hasAttribute(attribute)) {
                continue;
            }
            if (Math.abs(instance.getBaseValue() - oldDefaults.getBaseValue(attribute)) < 1.0E-9) {
                instance.setBaseValue(newDefaults.getBaseValue(attribute));
            }
        }
    }

    private static void rebaseHealth(LivingEntity old, LivingEntity made) {
        boolean full = old.getHealth() >= old.getMaxHealth();
        if (full) {
            made.setHealth(made.getMaxHealth());
        } else {
            made.setHealth(Math.min(old.getHealth(), made.getMaxHealth()));
        }
    }
}
