package dev.movingcastle.thaumichorizons.tools.focus;

import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THTools;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Effect: the Illumination focus ("Let there be light"). Aimed at a block (a Touch delivery in the preset) it leaves a light orb in
 * the empty cell beside the face. Settings: {@code colour} (the 16 dye colours) and {@code solar} (the orb burns undead).
 */
public final class IlluminationEffect extends AbstractEffectBehavior {
    public static final IlluminationEffect INSTANCE = new IlluminationEffect();
    public static final MapCodec<IlluminationEffect> CODEC = MapCodec.unit(INSTANCE);

    private IlluminationEffect() {
    }

    @Override
    public SpellBehaviorType<?> type() {
        return THTools.ILLUMINATION.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(ctx.caster() instanceof ServerPlayer player) || index > 0 || target.block().isEmpty()) {
            return;
        }
        BlockHitResult hit = target.block().get();
        Illumination.place(player, ctx.level(), hit.getBlockPos(), hit.getDirection(), ctx.setting("colour"), ctx.setting("solar") > 0);
    }
}
