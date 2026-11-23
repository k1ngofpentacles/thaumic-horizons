package dev.movingcastle.thaumichorizons.tools;

import dev.movingcastle.thaumichorizons.registry.THTools;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * The thrown Blast Phial (original {@code EntityBlastPhial extends EntityPotion}). Impact is vanilla {@link ThrownPotion#onHit}: the
 * stack's potion contents splash every living thing within 4 blocks (2 vertically), the effect strength falling off with distance (a
 * direct hit gets it in full); no damage and no explosion of its own. The renderer draws the item stack (tinted by the potion colour).
 */
public class ThrownBlastPhial extends ThrownPotion {
    public ThrownBlastPhial(EntityType<? extends ThrownBlastPhial> type, Level level) {
        super(type, level);
    }

    public ThrownBlastPhial(Level level, LivingEntity owner) {
        super(THTools.THROWN_BLAST_PHIAL.get(), level);
        this.setOwner(owner);
        this.setPos(owner.getX(), owner.getEyeY() - 0.1F, owner.getZ());
    }

    /** The splash an impact gives, at the phial's current position (the tests use it; a real impact reaches the same code). */
    public void burst() {
        this.onHit(new BlockHitResult(this.position(), Direction.UP, this.blockPosition(), false));
    }

    @Override
    protected Item getDefaultItem() {
        return THTools.BLAST_PHIAL.get();
    }
}
