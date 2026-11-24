package dev.movingcastle.thaumichorizons.planar.plane;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Applies a plane's stored potion effects (see {@link PlaneEffectRules}): every 100 ticks, only when the pocket dimension holds a player. */
public final class PlaneEffectsTicker {
    public static final ResourceKey<Level> POCKET = ResourceKey.create(Registries.DIMENSION, ThaumicHorizons.id("pocket_plane"));

    private PlaneEffectsTicker() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(PlaneEffectsTicker::onTick);
    }

    private static void onTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % PlaneEffectRules.INTERVAL != 0) {
            return;
        }
        ServerLevel level = server.getLevel(POCKET);
        if (level == null || level.players().isEmpty()) {
            return; // nothing runs while the dimension is empty
        }
        PlaneData data = PlaneData.get(server);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            PlaneRecord rec = data.get(PlaneRecord.idAtZ((int) Math.floor(player.getZ())));
            if (rec == null || rec.effects().isEmpty()) {
                continue;
            }
            if (!PlaneEffectRules.inside(player.getX(), player.getY() - PlanePlan.Y, player.getZ() - PlaneRecord.zCentre(rec.id()), rec.radius())) {
                continue;
            }
            for (PlaneEffectRules.Effect e : PlaneEffectRules.effects(rec.effects())) {
                BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(e.id())).ifPresent(holder ->
                        player.addEffect(new MobEffectInstance(holder, PlaneEffectRules.DURATION, e.amplifier(), true, false, true)));
            }
        }
    }
}
