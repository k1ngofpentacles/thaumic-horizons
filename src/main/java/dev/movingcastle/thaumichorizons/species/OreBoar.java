package dev.movingcastle.thaumichorizons.species;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Original {@code EntityOrePig} (Ore Boar): a stony pig that runs to loose cobblestone, eats it and now and then excretes a
 * nugget. Each cobblestone adds 1-15 to a counter (average 8); at 100 it drops a nugget and keeps the remainder (about 12.5
 * cobblestone per nugget). Loot: 1-3 stone (+0..looting), no pork (data loot table).
 *
 * <p>Deviations (plain bugs): the original's reach test started at 128 where the scan box is 16 blocks (an effective 11.3
 * blocks); it is the full 16 here, and a stale target is never reused.
 */
public class OreBoar extends Pig {
    /** The counter, saved as {@code percent}. */
    public int nuggetPercent;

    public OreBoar(EntityType<? extends Pig> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(9, new EatStoneGoal(this));
    }

    /** One cobblestone eaten: the counter climbs 1-15, and at 100 a nugget drops. */
    public void eatStone() {
        nuggetPercent += random.nextInt(15) + 1;
        if (nuggetPercent >= 100) {
            nuggetPercent -= 100;
            excreteNugget();
        }
    }

    public void excreteNugget() {
        ItemStack nugget = rollNugget(random);
        if (!nugget.isEmpty()) {
            spawnAtLocation(nugget, 0.3F);
        }
    }

    /**
     * The original table, a roll of 0..74: under 6 gold nugget (8%), under 12 silver (8%), under 20 copper (10.7%), under 30 tin
     * (13.3%), under 40 lead (13.3%), under 50 quicksilver drop (13.3%), else iron nugget (33.3%). A metal no mod in the pack has
     * is re-rolled (the original's recursion), so the others scale up.
     */
    public static ItemStack rollNugget(RandomSource random) {
        for (int tries = 0; tries < 64; tries++) {
            Item item = nuggetFor(random.nextInt(75));
            if (item != null) {
                return new ItemStack(item);
            }
        }
        return new ItemStack(Items.IRON_NUGGET);
    }

    /** The nugget of one roll (0..74), or null when no mod in the pack has that metal (the caller re-rolls). */
    @Nullable
    public static Item nuggetFor(int roll) {
        if (roll < 6) {
            return Items.GOLD_NUGGET;
        } else if (roll < 12) {
            return firstOf("c:nuggets/silver");
        } else if (roll < 20) {
            return firstOf("c:nuggets/copper");
        } else if (roll < 30) {
            return firstOf("c:nuggets/tin");
        } else if (roll < 40) {
            return firstOf("c:nuggets/lead");
        } else if (roll < 50) {
            Item quicksilver = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("thaumaturge", "nugget_quicksilver"));
            return quicksilver == Items.AIR ? null : quicksilver;
        }
        Item iron = firstOf("c:nuggets/iron");
        return iron == null ? Items.IRON_NUGGET : iron;
    }

    /** The first item of an item tag, preferring Thaumaturge's own (stable order), or null when the tag is empty. */
    @Nullable
    public static Item firstOf(String tag) {
        TagKey<Item> key = TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.parse(tag));
        Item best = null;
        for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(key)) {
            Item item = holder.value();
            if (best == null || (BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("thaumaturge")
                    && !BuiltInRegistries.ITEM.getKey(best).getNamespace().equals("thaumaturge"))) {
                best = item;
            }
        }
        return best;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("percent", nuggetPercent);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nuggetPercent = tag.getInt("percent");
    }

    /** Original {@code EntityAIEatStone}. */
    public static final class EatStoneGoal extends Goal {
        private static final double RANGE = 16.0;
        private final OreBoar boar;
        @Nullable
        private ItemEntity target;
        private int count;

        public EatStoneGoal(OreBoar boar) {
            this.boar = boar;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            target = null;
            AABB box = boar.getBoundingBox().inflate(RANGE);
            List<ItemEntity> items = boar.level().getEntitiesOfClass(ItemEntity.class, box,
                    i -> i.getItem().is(Items.COBBLESTONE) && !i.hasPickUpDelay());
            double best = RANGE * RANGE;
            for (ItemEntity item : items) {
                double d = boar.distanceToSqr(item);
                if (d < best) {
                    best = d;
                    target = item;
                }
            }
            return target != null;
        }

        @Override
        public void start() {
            count = 500;
            if (target != null) {
                boar.getNavigation().moveTo(target, 1.25);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return count-- > 0 && target != null && target.isAlive() && !boar.getNavigation().isDone();
        }

        @Override
        public void stop() {
            target = null;
            boar.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (target == null) {
                return;
            }
            boar.getLookControl().setLookAt(target, 10.0F, boar.getMaxHeadXRot());
            if (boar.distanceToSqr(target) <= 2.0) {
                ItemStack stack = target.getItem();
                stack.shrink(1);
                if (stack.isEmpty()) {
                    target.discard();
                    target = null;
                } else {
                    target.setItem(stack);
                }
                RandomSource r = boar.getRandom();
                boar.playSound(SoundEvents.PLAYER_BURP, 0.2F, ((r.nextFloat() - r.nextFloat()) * 0.7F + 1.0F) * 2.0F);
                boar.eatStone();
            }
        }
    }
}
