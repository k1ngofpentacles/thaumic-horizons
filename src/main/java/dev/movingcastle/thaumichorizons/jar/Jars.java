package dev.movingcastle.thaumichorizons.jar;

import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaList;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import dev.movingcastle.thaumichorizons.registry.THItems;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The critter jar's rules (original {@code BlockSoulJar}, {@code TileSoulJar}, {@code ItemFocusContainment}): which stack is an empty
 * jar, how a creature is written into a jar and read back, and the release. The creature is the shared
 * {@link THDataComponents#CRITTER} component: the entity's full save data plus {@code id}, {@code th_name} and (H2) {@code th_soul}.
 */
public final class Jars {
    public static final String NAME = "th_name";
    public static final String SOUL = "th_soul";

    private Jars() {
    }

    /** An empty warded jar: Thaumaturge's normal jar item holding no essentia (original: TC4 jar, meta 0). */
    public static boolean isEmptyJar(ItemStack stack) {
        if (!stack.is(TTItems.JAR_NORMAL.get())) {
            return false;
        }
        EssentiaList contents = stack.get(TTDataComponents.ESSENTIA_CONTENTS.get());
        return contents == null || contents.isEmpty();
    }

    /** The slot of an empty jar in the main inventory, or -1. */
    public static int findEmptyJar(Player player) {
        var items = player.getInventory().items;
        for (int i = 0; i < items.size(); i++) {
            if (isEmptyJar(items.get(i))) {
                return i;
            }
        }
        return -1;
    }

    /** Whether the filled jar fits once one empty jar is taken (original {@code canJarEntity}: the stack of one frees its slot). */
    public static boolean hasRoomAfterTaking(Player player, int jarSlot) {
        var items = player.getInventory().items;
        if (items.get(jarSlot).getCount() <= 1) {
            return true;
        }
        for (ItemStack s : items) {
            if (s.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** True when the player carries an empty jar and has room for the filled one. */
    public static boolean canJar(Player player) {
        int slot = findEmptyJar(player);
        return slot >= 0 && hasRoomAfterTaking(player, slot);
    }

    /**
     * Writes a creature for a jar: its whole save data (health, age, owner, traits and attachments, equipment and chest included, as the
     * original kept everything), minus passengers, the UUID (a fresh one is made on release) and the leash, with the entity id and name.
     */
    public static CompoundTag write(Entity entity) {
        CompoundTag tag = new CompoundTag();
        entity.saveWithoutId(tag);
        for (String key : new String[] {"Passengers", "UUID", "leash", "Leash"}) {
            tag.remove(key);
        }
        ListTag still = new ListTag();
        still.add(DoubleTag.valueOf(0.0));
        still.add(DoubleTag.valueOf(0.0));
        still.add(DoubleTag.valueOf(0.0));
        tag.put("Motion", still);
        tag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
        tag.putString(NAME, entity.getName().getString());
        tag.putBoolean(SOUL, false);
        return tag;
    }

    /** A filled jar item for a creature. */
    public static ItemStack jarStack(CompoundTag creature) {
        ItemStack stack = new ItemStack(THItems.SOUL_JAR.get());
        stack.set(THDataComponents.CRITTER.get(), CustomData.of(creature));
        return stack;
    }

    /**
     * Captures a creature into an empty jar of the player (server): one jar is taken, the filled jar is given (dropped when the inventory
     * is full), the creature is removed without loot or experience. Returns the filled jar, or null when the player has no jar or room.
     */
    @Nullable
    public static ItemStack capture(Player player, LivingEntity creature) {
        int slot = findEmptyJar(player);
        if (slot < 0 || !hasRoomAfterTaking(player, slot)) {
            return null;
        }
        // a Lost Soul is not jarred as an entity: the jar holds its soul (original ItemFocusContainment: a bare soul jar)
        ItemStack jar = creature instanceof dev.movingcastle.thaumichorizons.entity.LostSoul
                ? dev.movingcastle.thaumichorizons.soul.Souls.soulJar(null) : jarStack(write(creature));
        player.getInventory().items.get(slot).shrink(1);
        creature.discard();
        if (!player.getInventory().add(jar)) {
            player.drop(jar, false);
        }
        return jar;
    }

    /** The creature a stack or block holds as a fresh, unspawned entity (no {@code finalizeSpawn}), or empty (soul jars, bad data). */
    public static Optional<Entity> create(CompoundTag creature, net.minecraft.world.level.Level level) {
        if (creature.getBoolean(SOUL) || !creature.contains("id")) {
            return Optional.empty();
        }
        return EntityType.create(creature.copy(), level);
    }

    /**
     * Wand release (original {@code TileSoulJar.onWandRightClick}): the jar block is removed without a drop, the creature is rebuilt from
     * its data at the block centre (an unowned tameable is tamed to the releaser), glass breaks. Returns whether it released.
     */
    public static boolean release(ServerLevel level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof SoulJarBlockEntity jar) || jar.creature() == null || jar.isSoul()) {
            return false;
        }
        Optional<Entity> made = create(jar.creature(), level);
        if (made.isEmpty()) {
            return false;
        }
        Entity entity = made.get();
        BlockState state = level.getBlockState(pos);
        level.removeBlock(pos, false);
        entity.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        entity.setDeltaMovement(0.0, 0.0, 0.0);
        if (entity instanceof TamableAnimal tame && tame.getOwnerUUID() == null) {
            tame.tame(player);
        }
        level.addFreshEntity(entity);
        level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 0.9F, 0.9F + level.random.nextFloat() * 0.2F);
        level.levelEvent(2001, pos, Block.getId(state));
        player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return true;
    }

    /** Placeholder so the block is referenced from here for the class loader order in tests. */
    public static boolean isJarBlock(BlockState state) {
        return state.is(THBlocks.SOUL_JAR.get());
    }
}
