package dev.movingcastle.thaumichorizons.tools.focus;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.damagesource.TTDamageSources;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.tools.AspectDrops;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Disintegration focus's rules (original {@code ItemFocusDisintegration}). Held on a block that has aspects it unmakes it into
 * crystals (one stack per aspect, one crystal per point) and no other drop; on a creature it deals dissolve damage (the host's liquid
 * death rule drops crystals from what it kills) and, with enervation, slows it; on a dropped item with aspects it turns the stack into
 * crystals. Players are immune, as the original's {@code EntityLiving} check made them.
 * <p>
 * Progress per block: {@code 0.05 + 0.015 x potency} per tick against the block's hardness (stone: 30 ticks). Each block, item stack
 * or creature tick costs 0.30 ignis, 0.30 perditio and 0.30 terra (0.12 of each per tick on a creature), paid from the hotbar wands on
 * top of the beam's own cost. Fix over the original: an item stack is only removed when its payment succeeded.
 */
public final class Disintegration {
    /** Centivis of each of ignis, perditio and terra per block or item stack (original 0.30). */
    public static final int BLOCK_COST = 30;
    /** Centivis of each per tick on a creature (original 0.12). */
    public static final int CREATURE_COST = 12;
    private static final int SOUND_GAP = 2;

    private Disintegration() {
    }

    public enum Result { NOTHING, PROGRESS, DONE, NO_VIS }

    /** Settings of a cast: {@code potency} 0-3, {@code enervation} 0-2, 3x3x3. */
    public record Settings(int potency, int enervation, boolean enlarge) {
    }

    static java.util.Map<net.minecraft.resources.ResourceKey<com.leclowndu93150.thaumaturge.api.aspect.IAspect>, Integer> block() {
        return FocusSupport.cost(BLOCK_COST, BLOCK_COST, BLOCK_COST, 0);
    }

    /** Whether a dropped item can be unmade: it has aspects and is not already a crystal. */
    public static boolean unmakable(ItemStack stack) {
        return !stack.isEmpty() && !stack.is(TTItems.ESSENTIA_CRYSTAL.get()) && !AspectIndexAccess.of(stack).isEmpty();
    }

    /** Unmakes one block as above, paying 0.30 x3; false when it has no aspects, is protected or the vis is short. */
    public static boolean process(ServerPlayer player, ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0.0F) {
            return false;
        }
        AspectList aspects = AspectDrops.aspectsOf(state);
        if (aspects.isEmpty() || !FocusSupport.mayBreak(player, level, pos, state)) {
            return false;
        }
        if (!FocusSupport.pay(player, block())) {
            return false;
        }
        AspectDrops.spawn(level, Vec3.atCenterOf(pos), aspects, 1);
        level.removeBlock(pos, false);
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
        return true;
    }

    /** One pulse of the channelled beam at game time {@code now}. */
    public static Result pulse(ServerPlayer player, ServerLevel level, SpellTarget target, Settings settings, long now) {
        FocusSupport.Track track = FocusSupport.track(FocusSupport.disintegration(), player);
        int ticks = FocusSupport.ticksSince(track, now);
        track.last = now;
        Vec3 at = target.position();
        if (target.entity().orElse(null) instanceof Mob living) {
            if (!FocusSupport.pay(player, FocusSupport.cost(CREATURE_COST * ticks, CREATURE_COST * ticks, CREATURE_COST * ticks, 0))) {
                return Result.NO_VIS;
            }
            living.hurt(TTDamageSources.dissolve(level), 0.5F + 0.25F * settings.potency() + 0.5F * settings.enervation());
            if (settings.enervation() > 0 && living.isAlive()) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            }
            level.sendParticles(ParticleTypes.END_ROD, living.getX(), living.getY(0.5), living.getZ(), 5, 0.2, 0.3, 0.2, 0.05);
            sound(level, track, now, living.position());
            return Result.PROGRESS;
        }
        boolean any = false;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(at, 1.2, 1.2, 1.2), ItemEntity::isAlive)) {
            ItemStack stack = entity.getItem();
            if (!unmakable(stack)) {
                continue;
            }
            if (!FocusSupport.pay(player, block())) {
                return Result.NO_VIS;
            }
            AspectDrops.spawn(level, entity.position(), AspectIndexAccess.of(stack), stack.getCount());
            entity.discard();
            any = true;
        }
        if (any) {
            sound(level, track, now, at);
            return Result.PROGRESS;
        }
        if (target.block().isEmpty()) {
            return Result.NOTHING;
        }
        BlockPos pos = target.block().get().getBlockPos();
        BlockState state = level.getBlockState(pos);
        float hardness = state.getDestroySpeed(level, pos);
        if (track.pos == null || !track.pos.equals(pos) || track.state != state) {
            track.state = state;
            track.pos = pos.immutable();
            track.progress = 0.0;
            track.plan = AspectDrops.aspectsOf(state).isEmpty() || state.isAir() || hardness < 0.0F ? Boolean.FALSE : Boolean.TRUE;
            ticks = 1;
        }
        if (track.plan != Boolean.TRUE) {
            return Result.NOTHING;
        }
        if (!FocusSupport.canPay(player, block())) {
            return Result.NO_VIS;
        }
        track.progress += ticks * (0.05 + 0.015 * settings.potency());
        level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.02);
        sound(level, track, now, at);
        if (track.progress < hardness) {
            return Result.PROGRESS;
        }
        track.progress = 0.0;
        track.pos = null;
        boolean changed = false;
        int reach = settings.enlarge() ? 1 : 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-reach, -reach, -reach), pos.offset(reach, reach, reach))) {
            changed |= process(player, level, p.immutable());
        }
        return changed ? Result.DONE : Result.NO_VIS;
    }

    private static void sound(ServerLevel level, FocusSupport.Track track, long now, Vec3 at) {
        if (now - track.lastSound >= SOUND_GAP) {
            track.lastSound = now;
            level.playSound(null, at.x, at.y, at.z, TTSounds.ZAP.get(), SoundSource.PLAYERS, 0.3F, 1.0F);
        }
    }
}
