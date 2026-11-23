package dev.movingcastle.thaumichorizons.golem;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.registry.THGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Making a powder golem from a block (powder and focus share this) and packing a permanent one into its item and back. */
public final class PowderGolems {
    /** Powder: 60 seconds. Focus: 30 seconds plus 10 per Extend. */
    public static final int POWDER_TICKS = 1200;
    public static final int FOCUS_BASE_TICKS = 600;
    public static final int FOCUS_EXTEND_TICKS = 200;

    public enum Result {
        /** The golem was made. */
        OK,
        /** Not an animatable block. */
        INVALID,
        /** Spawn protection, adventure mode or another mod's break handler refused. */
        DENIED
    }

    private PowderGolems() {
    }

    /** Whether {@code player} may turn the block at {@code pos} into a golem right now (no side effects). */
    public static Result check(ServerLevel level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        if (!GolemMaterials.valid(level, pos, state)) {
            return Result.INVALID;
        }
        if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, Direction.UP, ItemStack.EMPTY)) {
            return Result.DENIED;
        }
        BlockEvent.BreakEvent event = new BlockEvent.BreakEvent(level, pos, state, player);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled() ? Result.DENIED : Result.OK;
    }

    /** Original {@code ItemGolemPowder.onItemUse} / focus use: the block becomes a golem standing where it was, owned by the player. */
    public static Result animate(ServerLevel level, BlockPos pos, Player player, int ticks, boolean berserk, boolean kaboom) {
        Result r = check(level, pos, player);
        if (r != Result.OK) {
            return r;
        }
        BlockState state = level.getBlockState(pos);
        EntityPowderGolem golem = THGolem.POWDER_GOLEM.get().create(level);
        golem.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, player.getYRot() + 180.0F, 0.0F);
        golem.setup(state, ticks, berserk, kaboom, false, player);
        level.destroyBlock(pos, false, player);   // breaking particles and sound, no drops
        level.addFreshEntity(golem);
        level.playSound(null, pos, TTSounds.WAND.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.25, 0.3, 0.25, 0.02);
        return Result.OK;
    }

    // ------------------------------------------------------------------ the Animated Golem item

    /** A permanent golem as an item (original bell pickup): block, flags, health, colour and name. */
    public static ItemStack pack(EntityPowderGolem golem) {
        ItemStack stack = new ItemStack(THGolem.ANIMATED_GOLEM.get());
        CompoundTag tag = new CompoundTag();
        tag.put("block", NbtUtils.writeBlockState(golem.getBlockState()));
        tag.putBoolean("berserk", golem.isBerserk());
        tag.putBoolean("kaboom", golem.isKaboom());
        tag.putFloat("health", golem.getHealth());
        tag.putByte("color", golem.color());
        stack.set(THGolem.GOLEM_DATA.get(), CustomData.of(tag));
        if (golem.hasCustomName()) {
            stack.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, golem.getCustomName());
        }
        return stack;
    }

    /** Placing the item: the golem comes back, permanent and owned by the placer. Null if the item has no golem data. */
    public static EntityPowderGolem unpack(ServerLevel level, ItemStack stack, Player owner, double x, double y, double z) {
        CustomData data = stack.get(THGolem.GOLEM_DATA.get());
        if (data == null || !data.contains("block")) {
            return null;
        }
        CompoundTag tag = data.copyTag();
        BlockState state = NbtUtils.readBlockState(level.registryAccess().lookupOrThrow(Registries.BLOCK), tag.getCompound("block"));
        if (state.is(Blocks.AIR)) {
            return null;
        }
        EntityPowderGolem golem = THGolem.POWDER_GOLEM.get().create(level);
        golem.moveTo(x, y, z, owner.getYRot() + 180.0F, 0.0F);
        golem.setup(state, 0, tag.getBoolean("berserk"), tag.getBoolean("kaboom"), true, owner);
        if (tag.contains("health")) {
            golem.setHealth(Math.min(golem.getMaxHealth(), Math.max(1.0F, tag.getFloat("health"))));
        }
        golem.setGolemColor(tag.getByte("color"));
        if (stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
            golem.setCustomName(stack.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
        }
        level.addFreshEntity(golem);
        return golem;
    }
}
