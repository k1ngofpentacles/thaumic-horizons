package dev.movingcastle.thaumichorizons.lens;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THLens;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The night-vision lenses (decision H5): a hidden server-side night vision refreshed once a second while worn, marked as ours in an
 * attachment so a real potion is never removed. Illumine works out of water, Echo only in water.
 * <p>
 * The effect is not ambient: Thaumaturge Tinkers' Awakened Helm removes every ambient night vision each entity tick while the
 * helm is not active ({@code AwakenedHelm.update}), so an ambient one never lasted a tick in a pack with that mod.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class LensEvents {
    /** The effect's length; refreshed every 20 ticks, so it never drops under the flicker threshold of 200. */
    public static final int DURATION = 260;

    private LensEvents() {
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) {
            refresh(player);
        }
    }

    public static boolean wanted(LensType lens, boolean eyeInWater) {
        return lens == LensType.ILLUMINE && !eyeInWater || lens == LensType.ECHO && eyeInWater;
    }

    public static void refresh(ServerPlayer player) {
        LensType lens = LensManager.current(player);
        boolean want = lens != null && wanted(lens, player.isEyeInFluid(FluidTags.WATER));
        boolean ours = player.getData(THLens.NV_OURS);
        MobEffectInstance cur = player.getEffect(MobEffects.NIGHT_VISION);
        boolean looksOurs = cur != null && !cur.isVisible() && !cur.showIcon() && cur.getDuration() <= DURATION;
        if (ours && !looksOurs) {
            ours = false;
            player.setData(THLens.NV_OURS, false);
        }
        if (want) {
            if (cur == null || ours) {
                player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, DURATION, 0, false, false, false));
                player.setData(THLens.NV_OURS, true);
            }
        } else if (ours) {
            player.removeEffect(MobEffects.NIGHT_VISION);
            player.setData(THLens.NV_OURS, false);
        }
    }
}
