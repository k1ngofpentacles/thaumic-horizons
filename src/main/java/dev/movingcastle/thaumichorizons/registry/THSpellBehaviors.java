package dev.movingcastle.thaumichorizons.registry;

import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPartKind;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.focus.ContainmentEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Spell behaviours registered into Thaumaturge's behaviour registry; the part JSON in data/thaumichorizons/thaumaturge/spell_part wires them. */
public final class THSpellBehaviors {
    public static final DeferredRegister<SpellBehaviorType<?>> BEHAVIORS =
            DeferredRegister.create(SpellBehaviorType.REGISTRY_KEY, ThaumicHorizons.MODID);

    public static final DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<ContainmentEffect>> CONTAINMENT =
            register("containment", SpellPartKind.EFFECT, ContainmentEffect.CODEC);

    private static <B extends SpellBehavior> DeferredHolder<SpellBehaviorType<?>, SpellBehaviorType<B>> register(
            String name, SpellPartKind kind, MapCodec<B> codec) {
        return BEHAVIORS.register(name, () -> new SpellBehaviorType<>(kind, codec));
    }

    private THSpellBehaviors() {
    }
}
