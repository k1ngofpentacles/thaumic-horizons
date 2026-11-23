package dev.movingcastle.thaumichorizons.machine;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aura.VisRelayHelper;
import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import dev.movingcastle.thaumichorizons.registry.THMachines;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Original {@code TileSyntheticNode}, as a {@link BlockEntityNode} (jar-node style): wands tap it like a node (hold use, tapper and
 * preserve research), Jade and the thaumometer read it. It has no capacity until ethereal essence (an essentia crystal) is added
 * (+4 per crystal), never feeds, decays or discharges, and is a consumer of the Vis Relay network: every tick it
 * draws {@link #DRAW} cV (the original's 10 cV per tick; a dynamo offers only one tick of budget at a time) per aspect below capacity; a compound draws from each primal
 * component and uses the smallest amount. 100 cV make one point.
 */
public final class EtherealShardBlockEntity extends BlockEntityNode {
    public static final int INTERVAL = 1;
    public static final int DRAW = 10;
    /** Ticks to wait after a tick that found nothing to draw (no relay, or a dry network): idle must not scan every tick. */
    public static final int BACKOFF = 20;
    public static final int CV_PER_POINT = 100;
    public static final int CAPACITY_PER_ESSENCE = 4;

    private final Map<ResourceKey<IAspect>, Integer> fraction = new HashMap<>();
    /** Client: ring spin. */
    public float spin;
    private long waitUntil;

    public EtherealShardBlockEntity(BlockPos pos, BlockState state) {
        super(THMachines.ETHEREAL_SHARD_BE.get(), pos, state);
    }

    @Override
    protected boolean allowDischarge() {
        return false;
    }

    @Override
    protected boolean allowTypeBehavior() {
        return false;
    }

    /** Adds capacity for {@code count} essences of the aspect. */
    public void addCapacity(Holder<IAspect> aspect, int count) {
        this.aspectsBase = this.aspectsBase.add(aspect, CAPACITY_PER_ESSENCE * count);
        this.nodeChange();
    }

    /** Replaces the node tick: no feeding, decay, discharge or stability, only the draw from the relay network. */
    @Override
    public void serverTick(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || this.aspectsBase.isEmpty() || server.getGameTime() < this.waitUntil) {
            return;
        }
        boolean changed = false;
        boolean wanted = false;
        boolean got = false;
        for (AspectInstance cap : this.aspectsBase.entries()) {
            Holder<IAspect> aspect = cap.aspect();
            if (this.aspects.amountOf(aspect) >= cap.amount()) {
                continue;
            }
            wanted = true;
            Set<Holder<IAspect>> primals = new LinkedHashSet<>(EssentiaDynamoBlockEntity.primalsOf(aspect));
            int drawn = DRAW;
            for (Holder<IAspect> primal : primals) {
                drawn = Math.min(drawn, VisRelayHelper.drainCentivis(server, pos, primal.unwrapKey().orElseThrow(), DRAW, true));
            }
            if (drawn <= 0) {
                continue;
            }
            got = true;
            for (Holder<IAspect> primal : primals) {
                VisRelayHelper.drainCentivis(server, pos, primal.unwrapKey().orElseThrow(), drawn, false);
            }
            ResourceKey<IAspect> key = aspect.unwrapKey().orElseThrow();
            int total = this.fraction.merge(key, drawn, Integer::sum);
            int points = total / CV_PER_POINT;
            this.fraction.put(key, total % CV_PER_POINT);
            if (points > 0) {
                this.fill(aspect, points);
                changed = true;
            }
        }
        if (wanted && !got) {
            this.waitUntil = server.getGameTime() + BACKOFF;
        }
        if (changed) {
            this.setChanged();
        }
    }

    /** Drops the essences bound to the shard (original: capacity / 4 of each aspect, whatever the stored points). */
    public java.util.List<net.minecraft.world.item.ItemStack> essences(Level level) {
        java.util.List<net.minecraft.world.item.ItemStack> out = new java.util.ArrayList<>();
        for (AspectInstance cap : this.aspectsBase.entries()) {
            int count = cap.amount() / CAPACITY_PER_ESSENCE;
            while (count > 0) {
                int n = Math.min(count, 64);
                out.add(com.leclowndu93150.thaumaturge.content.taint.item.EssentiaCrystalFactory.of(cap.aspect(), n));
                count -= n;
            }
        }
        return out;
    }

    @Override
    public void clientTick(Level level, BlockPos pos) {
        this.spin += 2.0F;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag frac = new CompoundTag();
        this.fraction.forEach((k, v) -> {
            if (v > 0) {
                frac.putInt(k.location().toString(), v);
            }
        });
        tag.put("Fraction", frac);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.fraction.clear();
        CompoundTag frac = tag.getCompound("Fraction");
        for (String k : frac.getAllKeys()) {
            this.fraction.put(ResourceKey.create(IAspect.REGISTRY_KEY, ResourceLocation.parse(k)), frac.getInt(k));
        }
    }

    /** For tests: the stored points of an aspect. */
    public int stored(Holder<IAspect> aspect) {
        return this.aspects.amountOf(aspect);
    }

    /** For tests: set the capacity list directly. */
    public void setCapacity(AspectList base) {
        this.aspectsBase = base;
        this.nodeChange();
    }
}
