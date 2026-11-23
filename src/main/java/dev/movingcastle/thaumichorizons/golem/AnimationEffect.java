package dev.movingcastle.thaumichorizons.golem;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.spell.behavior.AbstractEffectBehavior;
import com.leclowndu93150.thaumaturge.api.spell.behavior.SpellBehaviorType;
import com.leclowndu93150.thaumaturge.api.spell.cast.CastContext;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.mojang.serialization.MapCodec;
import dev.movingcastle.thaumichorizons.registry.THGolem;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Effect: the Animation focus. Aimed at a block (a Touch delivery in the preset) it turns the block into a powder golem for 30 seconds
 * plus 10 per Extend. The vis cost depends on the block: {@link GolemType#visCost} centivis of each of the six primals, paid from the
 * caster's hotbar wands after the spell's own small cost (the original's per-material cost; its display of 1000 each was a bug, here
 * the part's description lists the real range). Nothing is spent when the block cannot be animated or the vis is short. Settings:
 * {@code extend} (0 to 3), {@code berserk} and {@code detonation} (0 or 1).
 */
public final class AnimationEffect extends AbstractEffectBehavior {
    public static final AnimationEffect INSTANCE = new AnimationEffect();
    public static final MapCodec<AnimationEffect> CODEC = MapCodec.unit(INSTANCE);

    private AnimationEffect() {
    }

    @Override
    public SpellBehaviorType<?> type() {
        return THGolem.ANIMATION.get();
    }

    @Override
    protected boolean widens() {
        return false;
    }

    /** The vis cost (centivis per primal) of animating a block of this type. */
    public static Map<ResourceKey<IAspect>, Integer> cost(GolemType type) {
        Map<ResourceKey<IAspect>, Integer> cost = new HashMap<>();
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            cost.put(primal, type.visCost);
        }
        return cost;
    }

    @Override
    protected void apply(CastContext ctx, SpellTarget target, float power, int index) {
        if (!(ctx.caster() instanceof ServerPlayer player) || index > 0 || target.block().isEmpty()) {
            return;
        }
        use(player, target.block().get().getBlockPos(), ctx.setting("extend"), ctx.setting("berserk") > 0, ctx.setting("detonation") > 0);
    }

    /** One cast on a block; the focus's rules (also called by tests). Returns the result of the animation, INVALID when nothing was spent. */
    public static PowderGolems.Result use(ServerPlayer player, BlockPos pos, int extend, boolean berserk, boolean kaboom) {
        var level = player.serverLevel();
        BlockState state = level.getBlockState(pos);
        PowderGolems.Result check = PowderGolems.check(level, pos, player);
        if (check != PowderGolems.Result.OK) {
            return check;
        }
        Map<ResourceKey<IAspect>, Integer> cost = cost(GolemMaterials.of(state));
        if (!player.getAbilities().instabuild && !WandVisHelper.consumeSpecificFromHotbar(player, cost, false)) {
            player.connection.send(new ClientboundSetActionBarTextPacket(
                    Component.translatable("thaumichorizons.golem.novis").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
            return PowderGolems.Result.DENIED;
        }
        PowderGolems.Result result = PowderGolems.animate(level, pos, player,
                PowderGolems.FOCUS_BASE_TICKS + PowderGolems.FOCUS_EXTEND_TICKS * Math.max(0, extend), berserk, kaboom);
        if (result == PowderGolems.Result.OK && !player.getAbilities().instabuild) {
            WandVisHelper.consumeSpecificFromHotbar(player, cost, true);
        }
        return result;
    }
}
