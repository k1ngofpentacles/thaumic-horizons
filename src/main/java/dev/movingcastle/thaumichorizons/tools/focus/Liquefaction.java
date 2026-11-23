package dev.movingcastle.thaumichorizons.tools.focus;

import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.content.equipment.RefiningResults;
import com.leclowndu93150.thaumaturge.content.infernalfurnace.InfernalBonus;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Liquefaction focus's rules (original {@code ItemFocusLiquefaction}). Held on a block it melts it: stone to a lava source, ice to
 * water, grass to dirt, leaves, plants, vines, snow and cobweb burn away, TNT is lit, anything with a furnace recipe is smelted in
 * place, and other flammable blocks catch fire. Held on an item it smelts the stack at once; held on a creature it burns it.
 * <p>
 * Progress per block: {@code speed = 0.15 + 0.05 x potency} per tick against a hardness of 20 for stone (about 133 ticks), 2 for a plain
 * smeltable (13 ticks) and 0.25 for everything else that melts or burns (immediate). Each block changed costs 0.40 ignis (the
 * original's price, paid from the hotbar wands on top of the beam's own small cost); the 3x3x3 setting pays per block. Purity smelts
 * an ore through its native cluster (double yield); nuggets add the infernal furnace's bonus nuggets (the data map
 * {@code thaumaturge:infernal_bonus}) at 45% per level. Block classes are the block tags {@code thaumichorizons:liquefy/*}.
 */
public final class Liquefaction {
    public static final TagKey<Block> TO_LAVA = tag("liquefy/to_lava");
    public static final TagKey<Block> TO_WATER = tag("liquefy/to_water");
    public static final TagKey<Block> TO_DIRT = tag("liquefy/to_dirt");
    public static final TagKey<Block> BURNS_AWAY = tag("liquefy/burns_away");

    /** Centivis of ignis per block or item stack changed (original 0.40). */
    public static final int BLOCK_COST = 40;
    /** Centivis of ignis per tick of burning a creature (original 0.15). */
    public static final int CREATURE_COST = 15;
    public static final double STONE_HARDNESS = 20.0;
    public static final double SMELT_HARDNESS = 2.0;
    public static final double QUICK_HARDNESS = 0.25;
    /** Chance of one bonus nugget per nuggets level (original 45%). */
    public static final float NUGGET_CHANCE = 0.45F;
    private static final int SOUND_GAP = 24;

    private Liquefaction() {
    }

    private static TagKey<Block> tag(String path) {
        return TagKey.create(Registries.BLOCK, ThaumicHorizons.id(path));
    }

    public enum Kind { NONE, LAVA, WATER, DIRT, BURN, TNT, SMELT, FIRE }

    /** What a block turns into and how much progress it takes. */
    public record Plan(Kind kind, double hardness, ItemStack result) {
        public static final Plan NONE = new Plan(Kind.NONE, 0.0, ItemStack.EMPTY);
    }

    public enum Result { NOTHING, PROGRESS, DONE, NO_VIS }

    /** Settings of a cast: {@code potency} 0-3, {@code nuggets} levels 0-3, purity, 3x3x3. */
    public record Settings(int potency, int nuggets, boolean purity, boolean enlarge) {
    }

    // ---------------------------------------------------------------- the block rules
    @Nullable
    private static ItemStack smelted(ServerLevel level, ItemStack input) {
        if (input.isEmpty()) {
            return null;
        }
        SingleRecipeInput recipeInput = new SingleRecipeInput(input);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, recipeInput, level)
                .map(holder -> holder.value().assemble(recipeInput, level.registryAccess())).filter(r -> !r.isEmpty()).orElse(null);
    }

    /** The smelting result of a block (through its native cluster when {@code purity} and it is an ore), or null. */
    @Nullable
    public static ItemStack smeltResult(ServerLevel level, BlockState state, boolean purity) {
        if (purity) {
            Item cluster = RefiningResults.clusterFor(state);
            if (cluster != null) {
                ItemStack result = smelted(level, new ItemStack(cluster));
                if (result != null) {
                    return result;
                }
            }
        }
        Item item = state.getBlock().asItem();
        return item == Items.AIR ? null : smelted(level, new ItemStack(item));
    }

    public static Plan plan(ServerLevel level, BlockPos pos, BlockState state, boolean purity) {
        if (state.isAir() || !state.getFluidState().isEmpty() || state.getDestroySpeed(level, pos) < 0.0F) {
            return Plan.NONE;
        }
        if (state.is(TO_LAVA)) {
            return new Plan(Kind.LAVA, STONE_HARDNESS, ItemStack.EMPTY);
        }
        if (state.getBlock() instanceof TntBlock) {
            return new Plan(Kind.TNT, QUICK_HARDNESS, ItemStack.EMPTY);
        }
        if (state.is(TO_DIRT)) {
            return new Plan(Kind.DIRT, QUICK_HARDNESS, ItemStack.EMPTY);
        }
        if (state.is(TO_WATER)) {
            return new Plan(Kind.WATER, QUICK_HARDNESS, ItemStack.EMPTY);
        }
        if (state.is(BURNS_AWAY)) {
            return new Plan(Kind.BURN, QUICK_HARDNESS, ItemStack.EMPTY);
        }
        ItemStack result = smeltResult(level, state, purity);
        boolean flammable = state.isFlammable(level, pos, Direction.UP);
        if (result != null) {
            return new Plan(Kind.SMELT, flammable ? QUICK_HARDNESS : SMELT_HARDNESS, result);
        }
        if (flammable) {
            return new Plan(Kind.FIRE, QUICK_HARDNESS, ItemStack.EMPTY);
        }
        return Plan.NONE;
    }

    /**
     * Changes one block as its plan says, paying 0.40 ignis; false when nothing changed (no plan, protected, no vis).
     */
    public static boolean process(ServerPlayer player, ServerLevel level, BlockPos pos, Settings settings) {
        BlockState state = level.getBlockState(pos);
        Plan plan = plan(level, pos, state, settings.purity());
        if (plan.kind() == Kind.NONE || !FocusSupport.mayBreak(player, level, pos, state)) {
            return false;
        }
        if (!FocusSupport.pay(player, FocusSupport.cost(BLOCK_COST, 0, 0, 0))) {
            return false;
        }
        switch (plan.kind()) {
            case LAVA -> level.setBlockAndUpdate(pos, Blocks.LAVA.defaultBlockState());
            case WATER -> {
                if (level.dimensionType().ultraWarm()) {
                    level.removeBlock(pos, false);
                } else {
                    level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                }
            }
            case DIRT -> level.setBlockAndUpdate(pos, Blocks.DIRT.defaultBlockState());
            case BURN -> level.removeBlock(pos, false);
            case TNT -> {
                state.onCaughtFire(level, pos, null, player);
                level.removeBlock(pos, false);
            }
            case FIRE -> level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
            case SMELT -> {
                int nuggets = nuggets(level, state, settings.nuggets());
                ItemStack result = plan.result().copy();
                if (result.getItem() instanceof BlockItem blockItem && result.getCount() == 1) {
                    level.setBlockAndUpdate(pos, blockItem.getBlock().defaultBlockState());
                } else {
                    level.removeBlock(pos, false);
                    drop(level, Vec3.atCenterOf(pos), result);
                }
                if (nuggets > 0) {
                    Optional<Item> nugget = nuggetItem(state);
                    nugget.ifPresent(item -> drop(level, Vec3.atCenterOf(pos), new ItemStack(item, nuggets)));
                }
            }
            default -> {
            }
        }
        return true;
    }

    private static void drop(ServerLevel level, Vec3 at, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, at.x, at.y, at.z, stack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }

    /** Original: the bonus stack starts at 0 and gains one nugget per nuggets level with a 45% chance each. */
    static int nuggets(ServerLevel level, BlockState state, int levels) {
        if (levels <= 0 || nuggetItem(state).isEmpty()) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < levels; i++) {
            if (level.random.nextFloat() < NUGGET_CHANCE) {
                n++;
            }
        }
        return n;
    }

    /** The nugget the infernal furnace's bonus table gives for this ore block, if any. */
    public static Optional<Item> nuggetItem(BlockState state) {
        Item item = state.getBlock().asItem();
        if (item == Items.AIR) {
            return Optional.empty();
        }
        List<InfernalBonus> bonuses = item.builtInRegistryHolder().getData(InfernalBonus.DATA_MAP);
        if (bonuses == null) {
            return Optional.empty();
        }
        for (InfernalBonus bonus : bonuses) {
            Optional<Holder<Item>> first = bonus.items().stream().findFirst();
            if (first.isPresent()) {
                return Optional.of(first.get().value());
            }
        }
        return Optional.empty();
    }

    // ---------------------------------------------------------------- one pulse of the beam
    /**
     * One pulse of the channelled beam at game time {@code now}. A creature takes {@code 1 + 0.5 x potency} fire damage (no ignition); an
     * item on the ground at the hit is smelted whole (one payment per stack); otherwise the block is worked on as above.
     */
    public static Result pulse(ServerPlayer player, ServerLevel level, SpellTarget target, Settings settings, long now) {
        FocusSupport.Track track = FocusSupport.track(FocusSupport.liquefaction(), player);
        int ticks = FocusSupport.ticksSince(track, now);
        track.last = now;
        Vec3 at = target.position();
        if (target.entity().orElse(null) instanceof Mob living) {   // original: EntityLiving, so players are immune
            if (!FocusSupport.pay(player, FocusSupport.cost(CREATURE_COST * ticks, 0, 0, 0))) {
                return Result.NO_VIS;
            }
            living.hurt(level.damageSources().inFire(), 1.0F + 0.5F * settings.potency());
            level.sendParticles(ParticleTypes.FLAME, living.getX(), living.getY(0.5), living.getZ(), 5, 0.2, 0.3, 0.2, 0.01);
            sound(level, track, now, living.position());
            return Result.PROGRESS;
        }
        boolean smeltedItem = false;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(at, 1.2, 1.2, 1.2), ItemEntity::isAlive)) {
            ItemStack stack = entity.getItem();
            ItemStack result = smelted(level, stack);
            if (result == null) {
                continue;
            }
            if (!FocusSupport.pay(player, FocusSupport.cost(BLOCK_COST, 0, 0, 0))) {
                return Result.NO_VIS;
            }
            ItemStack out = result.copy();
            out.setCount(Math.min(out.getMaxStackSize(), stack.getCount() * result.getCount()));
            entity.setItem(out);
            level.sendParticles(ParticleTypes.FLAME, entity.getX(), entity.getY(0.5), entity.getZ(), 5 * Math.min(3, stack.getCount()), 0.15, 0.15, 0.15, 0.01);
            smeltedItem = true;
        }
        if (smeltedItem) {
            sound(level, track, now, at);
            return Result.PROGRESS;
        }
        if (target.block().isEmpty()) {
            return Result.NOTHING;
        }
        BlockPos pos = target.block().get().getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (track.pos == null || !track.pos.equals(pos) || track.state != state) {
            track.state = state;
            track.pos = pos.immutable();
            track.progress = 0.0;
            track.plan = plan(level, pos, state, settings.purity());
            ticks = 1;
        }
        Plan plan = (Plan) track.plan;
        if (plan == null || plan.kind() == Kind.NONE) {
            return Result.NOTHING;
        }
        if (!FocusSupport.canPay(player, FocusSupport.cost(BLOCK_COST, 0, 0, 0))) {
            return Result.NO_VIS;
        }
        track.progress += ticks * (0.15 + 0.05 * settings.potency());
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.01);
        sound(level, track, now, at);
        if (track.progress < plan.hardness()) {
            return Result.PROGRESS;
        }
        track.progress = 0.0;
        track.pos = null;
        boolean changed = false;
        int reach = settings.enlarge() ? 1 : 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-reach, -reach, -reach), pos.offset(reach, reach, reach))) {
            changed |= process(player, level, p.immutable(), settings);
        }
        return changed ? Result.DONE : Result.NO_VIS;
    }

    private static void sound(ServerLevel level, FocusSupport.Track track, long now, Vec3 at) {
        if (now - track.lastSound >= SOUND_GAP) {
            track.lastSound = now;
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.3F, 1.0F);
        }
    }
}
