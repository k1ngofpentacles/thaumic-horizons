package dev.movingcastle.thaumichorizons.tools.focus;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THTools;
import net.minecraft.server.level.ServerPlayer;

/**
 * Effect: the Liquefaction focus ("The floor is lava! No, really."). A channelled beam melts, smelts or burns what it rests on; the
 * rules are in {@link Liquefaction}. Settings: {@code potency} (speed), {@code nuggets} (bonus nuggets from ores), {@code purity}
 * (ores through their native clusters), {@code enlarge} (3x3x3).
 */
public final class LiquefactionEffect extends AbstractEffectBehavior {
    public static final LiquefactionEffect INSTANCE = new LiquefactionEffect();
    public static final MapCodec<LiquefactionEffect> CODEC = MapCodec.unit(INSTANCE);

    private LiquefactionEffect() {
    }

    @Override
    public SpellBehaviorType<?> type() {
        return THTools.LIQUEFACTION.get();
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
        Liquefaction.pulse(player, ctx.level(), target,
                new Liquefaction.Settings(ctx.setting("potency"), ctx.setting("nuggets"), ctx.setting("purity") > 0, ctx.setting("enlarge") > 0),
                ctx.level().getGameTime());
    }
}
