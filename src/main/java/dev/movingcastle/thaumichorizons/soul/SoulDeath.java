package dev.movingcastle.thaumichorizons.soul;

import com.leclowndu93150.thaumaturge.content.device.mirror.ItemHandMirror;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.item.MirroredAmuletItem;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * What happens when a player dies (original {@code EventHandlerEntity.onPlayerHurt}, moved to {@link LivingDeathEvent} at high
 * priority: it fires only for deaths that really happen, after armour, absorption and totems). Order as the original: the Mirrored
 * Amulet first, then the Soul Beacon.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class SoulDeath {
    private SoulDeath() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled()) {
            return;
        }
        runAmulet(player);
        if (runBeacon(player)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- the amulet
    /** The worn amulet's slot, or null. */
    @Nullable
    private static top.theillusivec4.curios.api.SlotResult amulet(ServerPlayer player) {
        return CuriosApi.getCuriosInventory(player)
                .flatMap(inv -> inv.findFirstCurio(s -> s.getItem() instanceof MirroredAmuletItem)).orElse(null);
    }

    /**
     * Sends everything the player carries through the amulet's linked mirror (armour, off hand, inventory, other curios), emptying each
     * slot that went. If anything went, the amulet is destroyed and a Primordial Pearl drops where the player stood. A mirror that has
     * gone clears the link and stops the rest (original). Returns whether anything was transported.
     */
    public static boolean runAmulet(ServerPlayer player) {
        var found = amulet(player);
        if (found == null) {
            return false;
        }
        ItemStack amulet = found.stack();
        boolean any = false;
        boolean open = true;
        List<NonNullList<ItemStack>> lists = List.of(player.getInventory().armor, player.getInventory().offhand, player.getInventory().items);
        for (NonNullList<ItemStack> list : lists) {
            for (int i = 0; i < list.size() && open; i++) {
                ItemStack stack = list.get(i);
                if (stack.isEmpty()) {
                    continue;
                }
                if (ItemHandMirror.transport(amulet, stack.copy(), player)) {
                    list.set(i, ItemStack.EMPTY);
                    any = true;
                } else {
                    open = false;
                }
            }
        }
        ICuriosItemHandler curios = CuriosApi.getCuriosInventory(player).orElse(null);
        if (curios != null) {
            for (ICurioStacksHandler handler : curios.getCurios().values()) {
                IDynamicStackHandler stacks = handler.getStacks();
                for (int i = 0; i < stacks.getSlots() && open; i++) {
                    ItemStack stack = stacks.getStackInSlot(i);
                    if (stack.isEmpty() || stack == amulet || stack.getItem() instanceof MirroredAmuletItem) {
                        continue;
                    }
                    if (ItemHandMirror.transport(amulet, stack.copy(), player)) {
                        stacks.setStackInSlot(i, ItemStack.EMPTY);
                        any = true;
                    } else {
                        open = false;
                    }
                }
            }
        }
        if (any) {
            if (curios != null) {
                curios.getStacksHandler(found.slotContext().identifier())
                        .ifPresent(h -> h.getStacks().setStackInSlot(found.slotContext().index(), ItemStack.EMPTY));
            }
            ServerLevel level = player.serverLevel();
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, player.getX(), player.getEyeY(), player.getZ(), 40, 0.4, 0.5, 0.4, 0.1);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), TTSounds.CRAFTFAIL.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            ItemEntity pearl = new ItemEntity(level, player.getX(), player.getY(), player.getZ(), new ItemStack(TTItems.PRIMORDIAL_PEARL.get()));
            pearl.setUnlimitedLifetime();
            level.addFreshEntity(pearl);
        }
        return any;
    }

    // ---------------------------------------------------------------- the beacon
    /**
     * Reincarnation (original, with the fixes in the notes). Returns true when the death must be cancelled: the player has bound a
     * beacon, it still stands, and the pad under it is ready. The player is healed, cleansed and put into the vat; the rest of what they
     * carry (unless keepInventory) is dropped where they fell and flux fouls the air around. The binding is spent.
     */
    public static boolean runBeacon(ServerPlayer player) {
        GlobalPos target = SoulBinding.of(player).beacon().orElse(null);
        if (target == null) {
            return false;
        }
        ServerLevel beaconLevel = player.server.getLevel(target.dimension());
        if (beaconLevel == null) {
            return false;   // original: NPE; the binding stays, the death goes ahead
        }
        BlockPos beacon = target.pos();
        // Loads the beacon's chunk when it is not loaded (launch audit B1, kept on purpose). The original's getTileEntity loaded it too:
        // a bound beacon is a remote respawn point (another dimension, the far home base), and on success the player is teleported
        // there, which loads the chunk anyway. Skipping unloaded beacons would break the feature's main use. Cost: one chunk read
        // from disk per death of a player with a binding, never per tick.
        if (!(beaconLevel.getBlockEntity(beacon) instanceof SoulBeaconBlockEntity)) {
            SoulBinding.clear(player);   // the beacon is gone: the binding is stale
            return false;
        }
        SoulPad pad = SoulPad.at(beaconLevel, beacon.below());
        if (pad == null || !pad.ready()) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        double px = player.getX(), py = player.getY(), pz = player.getZ();
        level.explode(null, px, py + player.getEyeHeight(), pz, 0.0F, Level.ExplosionInteraction.NONE);
        // flux fallout: 25 tries within 7 blocks, goo at or below the feet, gas above
        for (int i = 0; i < 25; i++) {
            BlockPos at = BlockPos.containing(px + level.random.nextInt(15) - 7, py + level.random.nextInt(15) - 7, pz + level.random.nextInt(15) - 7);
            if (level.getBlockState(at).isAir()) {
                level.setBlock(at, (at.getY() <= player.getBlockY() + 1 ? TTBlocks.FLUX_GOO : TTBlocks.FLUX_GAS).get().defaultBlockState(), 3);
            }
        }
        if (!level.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            dropEverything(player);
        }
        player.removeAllEffects();
        player.clearFire();
        player.fallDistance = 0.0F;
        player.setHealth(player.getMaxHealth());
        Vec3 landing = pad.landing();
        if (beaconLevel != level || player.position().distanceToSqr(landing) > 0.01) {
            player.teleportTo(beaconLevel, landing.x, landing.y, landing.z, player.getYRot(), 0.0F);
        }
        beaconLevel.sendParticles(ParticleTypes.END_ROD, landing.x, landing.y + 0.5, landing.z, 20, 0.3, 0.6, 0.3, 0.05);
        beaconLevel.playSound(null, beacon, TTSounds.WHISPERS.get(), SoundSource.BLOCKS, 1.0F, 0.8F + beaconLevel.random.nextFloat() * 0.4F);
        pad.receive(player);
        SoulBinding.clear(player);
        return true;
    }

    private static void dropEverything(ServerPlayer player) {
        List<ItemStack> curioDrops = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(inv -> {
            for (ICurioStacksHandler handler : inv.getCurios().values()) {
                IDynamicStackHandler stacks = handler.getStacks();
                for (int i = 0; i < stacks.getSlots(); i++) {
                    if (!stacks.getStackInSlot(i).isEmpty()) {
                        curioDrops.add(stacks.getStackInSlot(i).copy());
                        stacks.setStackInSlot(i, ItemStack.EMPTY);
                    }
                }
            }
        });
        player.getInventory().dropAll();
        for (ItemStack stack : curioDrops) {
            player.drop(stack, true, false);
        }
    }
}
