package dev.movingcastle.thaumichorizons.boat;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The two boat items: vanilla boat placement (a ray of 5 blocks that stops on liquid), spawning our own boat entity. */
public final class ArcaneBoatItem extends Item {
    private static final Predicate<Entity> PICKABLE = EntitySelector.NO_SPECTATORS.and(Entity::isPickable);
    private final Supplier<? extends EntityType<? extends Boat>> type;

    public ArcaneBoatItem(Properties properties, Supplier<? extends EntityType<? extends Boat>> type) {
        super(properties.stacksTo(1));
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        Vec3 look = player.getViewVector(1.0F);
        List<Entity> near = level.getEntities(player, player.getBoundingBox().expandTowards(look.scale(5.0)).inflate(1.0), PICKABLE);
        Vec3 eye = player.getEyePosition();
        for (Entity e : near) {
            if (e.getBoundingBox().inflate(e.getPickRadius()).contains(eye)) {
                return InteractionResultHolder.pass(stack);
            }
        }
        Boat boat = this.type.get().create(level);
        if (boat == null) {
            return InteractionResultHolder.pass(stack);
        }
        Vec3 at = hit.getLocation();
        boat.setPos(at.x, at.y, at.z);
        boat.setYRot(player.getYRot());
        if (!level.noCollision(boat, boat.getBoundingBox())) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide()) {
            level.addFreshEntity(boat);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
            stack.consume(1, player);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Dispenser: places the boat on liquid it can float on in front (or just above it), else drops the item. */
    public static final class Dispense extends DefaultDispenseItemBehavior {
        private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();
        private final Supplier<? extends EntityType<? extends Boat>> type;

        public Dispense(Supplier<? extends EntityType<? extends Boat>> type) {
            this.type = type;
        }

        @Override
        public ItemStack execute(BlockSource source, ItemStack stack) {
            Direction dir = source.state().getValue(DispenserBlock.FACING);
            ServerLevel level = source.level();
            Vec3 c = source.center();
            double off = 0.5625 + 1.375 / 2.0;
            double x = c.x() + dir.getStepX() * off;
            double y = c.y() + dir.getStepY() * 1.125F;
            double z = c.z() + dir.getStepZ() * off;
            BlockPos front = source.pos().relative(dir);
            Boat boat = this.type.get().create(level);
            if (boat == null) {
                return this.fallback.dispense(source, stack);
            }
            boat.setYRot(dir.toYRot());
            double lift;
            if (boat.canBoatInFluid(level.getFluidState(front))) {
                lift = 1.0;
            } else if (level.getBlockState(front).isAir() && boat.canBoatInFluid(level.getFluidState(front.below()))) {
                lift = 0.0;
            } else {
                return this.fallback.dispense(source, stack);
            }
            boat.setPos(x, y + lift, z);
            level.addFreshEntity(boat);
            stack.shrink(1);
            return stack;
        }

        @Override
        protected void playSound(BlockSource source) {
            source.level().levelEvent(1000, source.pos(), 0);
        }
    }
}
