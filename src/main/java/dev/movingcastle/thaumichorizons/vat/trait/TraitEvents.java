package dev.movingcastle.thaumichorizons.vat.trait;

import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.item.SyringeUtil;
import dev.movingcastle.thaumichorizons.vat.InfusionData;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.ChatFormatting;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** The infusion effects that need an event: Enderheart's blink, Portability's jar and Instilled Loyalty's sit toggle. */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class TraitEvents {
    public static final ResourceLocation JAR = ThaumicHorizons.id("soul_jar");
    /** Original: +-32 horizontally, -32..+31 vertically. */
    private static final int SPREAD = 64;

    private TraitEvents() {
    }

    // ------------------------------------------------------------------ Enderheart

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide() || !event.getSource().is(DamageTypeTags.IS_PROJECTILE) || !InfusionTraits.has(victim, InfusionTraits.ENDERHEART)) {
            return;
        }
        event.setCanceled(true);
        blink(victim);
    }

    /** The reflexive blink: a random spot within 32 blocks (original: one attempt that may fail; here up to 16 tries). */
    public static boolean blink(LivingEntity mob) {
        if (!(mob.level() instanceof ServerLevel level)) {
            return false;
        }
        double ox = mob.getX();
        double oy = mob.getY();
        double oz = mob.getZ();
        for (int i = 0; i < 16; i++) {
            double x = ox + (level.random.nextDouble() - 0.5) * SPREAD;
            double y = oy + (level.random.nextInt(SPREAD) - SPREAD / 2);
            double z = oz + (level.random.nextDouble() - 0.5) * SPREAD;
            if (mob.randomTeleport(x, y, z, false)) {
                for (int k = 0; k < 2; k++) {
                    double px = k == 0 ? ox : mob.getX();
                    double py = k == 0 ? oy : mob.getY();
                    double pz = k == 0 ? oz : mob.getZ();
                    level.sendParticles(ParticleTypes.PORTAL, px, py + mob.getBbHeight() * 0.5, pz, 32, 0.4, 0.5, 0.4, 0.5);
                    level.playSound(null, px, py, pz, SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 1.0F, 1.0F);
                }
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ Portability and the sit toggle

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof LivingEntity target)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (held.getItem() instanceof ItemWand && InfusionTraits.has(target, InfusionTraits.PORTABILITY)) {
            if (jar(player, target)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if (target instanceof Mob mob && InfusionTraits.has(mob, InfusionTraits.INSTILLED_LOYALTY)
                && InfusionData.of(mob).owner().map(player.getUUID()::equals).orElse(false)) {
            InfusionData d = InfusionData.of(mob);
            boolean sit = !d.sitting();
            InfusionData.set(mob, d.withSitting(sit));
            player.sendSystemMessage(Component.literal(mob.getName().getString() + " ")
                    .append(Component.translatable(sit ? "message.thaumichorizons.start_sitting" : "message.thaumichorizons.stop_sitting"))
                    .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /**
     * Portability: a jar forms round the creature and drops at its feet carrying its data (original: the creature's entity data,
     * its name, and {@code isSoul=false}). Does nothing while the jar item does not exist (lane A's {@code soul_jar}).
     */
    public static boolean jar(ServerPlayer player, LivingEntity target) {
        return jar(player, target, BuiltInRegistries.ITEM.getOptional(JAR).orElse(null));
    }

    /** As {@link #jar(ServerPlayer, LivingEntity)} with the jar item given (tests use a stand-in). */
    public static boolean jar(ServerPlayer player, LivingEntity target, @org.jetbrains.annotations.Nullable Item jar) {
        if (jar == null) {
            return false;
        }
        ItemStack stack = SyringeUtil.makeSample(target, jar);
        ServerLevel level = (ServerLevel) target.level();
        level.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + target.getBbHeight() * 0.5, target.getZ(), 30, 0.4, 0.5, 0.4, 0.8);
        level.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.NEUTRAL, 0.6F, 1.4F);
        target.spawnAtLocation(stack);
        target.discard();
        return true;
    }
}
