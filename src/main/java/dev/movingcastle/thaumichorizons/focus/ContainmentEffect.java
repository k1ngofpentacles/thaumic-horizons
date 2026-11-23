package dev.movingcastle.thaumichorizons.focus;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THSpellBehaviors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Effect: the Containment focus ("Gotta catch 'em all"). Held on a creature through a beam it collapses a pocket of space around it
 * and puts it in an empty warded jar from the caster's inventory; see {@link Containment} for the rules. Settings: {@code potency}
 * (capture speed, original upgrade) and {@code slow} (original upgrade: the held creature is slowed).
 */
public final class ContainmentEffect extends AbstractEffectBehavior {
    public static final ContainmentEffect INSTANCE = new ContainmentEffect();
    public static final MapCodec<ContainmentEffect> CODEC = MapCodec.unit(INSTANCE);

    private ContainmentEffect() {
    }

    @Override
    public SpellBehaviorType<?> type() {
        return THSpellBehaviors.CONTAINMENT.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(ctx.caster() instanceof ServerPlayer player) || index > 0 || !(target.entity().orElse(null) instanceof LivingEntity living)) {
            return;
        }
        Containment.Result result = Containment.pulse(player, living, ctx.setting("potency"), ctx.setting("slow"), ctx.level().getGameTime());
        if (result == Containment.Result.NO_JAR) {
            ContainmentGate.refuse(player);
            player.stopUsingItem();
        }
    }
}
