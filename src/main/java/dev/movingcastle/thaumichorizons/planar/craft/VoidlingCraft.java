package dev.movingcastle.thaumichorizons.planar.craft;

import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.golem.EntityPowderGolem;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.VoidCraft;
import dev.movingcastle.thaumichorizons.registry.THGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Golem Animation Powder dropped into a stable rift: one voidling per powder, owned (by UUID, not by name) by whoever threw it. A powder
 * with no known thrower is left alone (the original did the same with a null thrower but stored the owner by name; a null name crashed
 * its golem's later chat).
 */
public final class VoidlingCraft implements VoidCraft.Handler {
    public static final VoidlingCraft INSTANCE = new VoidlingCraft();

    private VoidlingCraft() {
    }

    @Override
    public boolean claims(ItemStack stack) {
        return stack.is(THGolem.GOLEM_POWDER.get());
    }

    @Override
    public boolean claims(ItemEntity item) {
        return claims(item.getItem()) && item.getOwner() instanceof LivingEntity;
    }

    @Override
    public void handle(ServerLevel level, RiftBlockEntity rift, ItemEntity item) {
        if (!(item.getOwner() instanceof LivingEntity owner)) {
            return;
        }
        int n = item.getItem().getCount();
        item.discard();
        for (int i = 0; i < n; i++) {
            spawn(level, rift.getBlockPos(), owner);
        }
    }

    /** One voidling beside the rift, with the powder's sound and hearts. */
    public static EntityPowderGolem spawn(ServerLevel level, BlockPos pos, LivingEntity owner) {
        EntityPowderGolem golem = THGolem.POWDER_GOLEM.get().create(level);
        golem.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        golem.setupVoid(owner);
        level.addFreshEntity(golem);
        level.playSound(null, pos, TTSounds.WAND.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.HEART, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 5, 0.3, 0.3, 0.3, 0.0);
        return golem;
    }
}
