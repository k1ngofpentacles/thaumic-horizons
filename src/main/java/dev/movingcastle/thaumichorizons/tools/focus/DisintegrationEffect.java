package dev.movingcastle.thaumichorizons.tools.focus;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THTools;
import net.minecraft.server.level.ServerPlayer;

/**
 * Effect: the Disintegration focus ("Unmaking matter"). A channelled beam turns blocks, dropped items and (damaging them) creatures
 * into crystallised essentia; the rules are in {@link Disintegration}. Settings: {@code potency} (speed and damage),
 * {@code enervation} (more damage and slowness on creatures), {@code enlarge} (3x3x3).
 */
public final class DisintegrationEffect extends AbstractEffectBehavior {
    public static final DisintegrationEffect INSTANCE = new DisintegrationEffect();
    public static final MapCodec<DisintegrationEffect> CODEC = MapCodec.unit(INSTANCE);

    private DisintegrationEffect() {
    }

    @Override
    public SpellBehaviorType<?> type() {
        return THTools.DISINTEGRATION.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(ctx.caster() instanceof ServerPlayer player) || index > 0) {
            return;
        }
        Disintegration.pulse(player, ctx.level(), target,
                new Disintegration.Settings(ctx.setting("potency"), ctx.setting("enervation"), ctx.setting("enlarge") > 0), ctx.level().getGameTime());
    }
}
