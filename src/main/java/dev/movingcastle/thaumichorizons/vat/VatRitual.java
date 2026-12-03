package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.content.infusion.BlockPedestal;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionStabilitySurvey;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import dev.movingcastle.thaumichorizons.api.vat.PlayerRitual;
import dev.movingcastle.thaumichorizons.api.vat.PlayerRituals;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;

/**
 * State and survey of a creature infusion running in a vat (original {@code TileVat} mode 2). The vat controller keeps one of
 * these while the ritual runs; it is saved with the controller and synced, so the client draws the matrix from it.
 */
public final class VatRitual {
    /** The original's instability cap. */
    public static final int MAX_INSTABILITY = 25;
    /** Ticks per cycle. */
    public static final int CYCLE = 10;
    /** Pedestal scan: |dx|, |dz| within 8 of the vat, from just under the controller down 10. */
    public static final int RADIUS = 8;
    public static final int DEPTH = 10;
    /** Vis asked from the aura each cycle: the original's 100 centivis each of terra, aqua and ordo, as 3 vis (100 centivis = 1 vis). */
    public static final float VIS_REQUEST = 3.0F;

    /** Test hooks: switch the random instability events off, and count how many fired. Always true / ignored in play. */
    public static boolean eventsEnabled = true;
    public static int eventsTriggered;

    public final ResourceLocation recipe;
    public final List<Integer> remaining = new ArrayList<>();
    public final Map<ResourceKey<IAspect>, Integer> aspects = new LinkedHashMap<>();
    public int instability;
    public int recipeInstability;
    public int cycle;
    public int craftCount;
    public int itemCount;
    /** Set by the vat when essentia arrives; read once per cycle to see whether the draw failed. */
    public boolean arrived;
    @Nullable
    public UUID starter;

    public VatRitual(ResourceLocation recipe) {
        this.recipe = recipe;
    }

    /** True for a self-infusion of the standby effigy (H4): {@link #recipe} then names a {@code self_infusion} recipe. */
    public boolean self;

    /** True for a player ritual (for example Interstice's Signing): also {@link #self} (no creature subject); {@link #recipe} then names a recipe a registered {@link PlayerRitual} owns. */
    public boolean playerRitual;
    /** The player the ritual is for (saved by UUID; the object is found again after a reload). */
    @Nullable
    public UUID playerId;
    @Nullable
    public net.minecraft.server.level.ServerPlayer player;

    /** The ritual's player while present and alive; null once they left or died. */
    @Nullable
    public net.minecraft.server.level.ServerPlayer player(ServerLevel level) {
        net.minecraft.server.level.ServerPlayer p = player;
        if (p == null || p.isRemoved() || p.hasDisconnected()) {
            p = playerId == null || level.getServer() == null ? null : level.getServer().getPlayerList().getPlayer(playerId);
            if (p == null && player != null && player instanceof net.neoforged.neoforge.common.util.FakePlayer && !player.isRemoved()) {
                p = player;   // a fake player is never on the player list
            }
            player = p;
        }
        return p != null && p.isAlive() ? p : null;
    }

    /** The saved recipe, when it is a {@link RitualRecipe} owned by a registered {@link PlayerRitual}; null otherwise (owner gone). */
    @Nullable
    public RitualRecipe playerRecipe(ServerLevel level) {
        var holder = level.getRecipeManager().byKey(recipe);
        return holder.isPresent() && holder.get().value() instanceof RitualRecipe r && owner(r) != null ? r : null;
    }

    /** The registered player ritual that owns the recipe, or null. */
    @Nullable
    public static PlayerRitual owner(RitualRecipe recipe) {
        for (PlayerRitual p : PlayerRituals.all()) {
            if (p.owns(recipe)) {
                return p;
            }
        }
        return null;
    }

    @Nullable
    public RitualRecipe recipe(ServerLevel level) {
        if (playerRitual) {
            return playerRecipe(level);
        }
        if (self) {
            return selfRecipe(level);
        }
        return dev.movingcastle.thaumichorizons.ThaumicHorizonsApi.infusion(level, recipe);
    }

    @Nullable
    public SelfInfusionRecipe selfRecipe(ServerLevel level) {
        var holder = level.getRecipeManager().byKey(recipe);
        return holder.isPresent() && holder.get().value() instanceof SelfInfusionRecipe r ? r : null;
    }

    // ------------------------------------------------------------------ survey

    /**
     * The pedestals: in every column within {@link #RADIUS} of the vat the first pedestal found going down from just under the
     * controller (original {@code getSurroundings}).
     */
    public static List<BlockPos> pedestals(ServerLevel level, BlockPos controller) {
        List<BlockPos> out = new ArrayList<>();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) {
            for (int dz = -RADIUS; dz <= RADIUS; dz++) {
                for (int dy = 1; dy <= DEPTH; dy++) {
                    cursor.set(controller.getX() + dx, controller.getY() - dy, controller.getZ() + dz);
                    if (level.hasChunkAt(cursor) && level.getBlockState(cursor).getBlock() instanceof BlockPedestal) {
                        out.add(cursor.immutable());
                        break;
                    }
                }
            }
        }
        return out;
    }

    /** The items on pedestals that hold one (original: slot 0 of each pedestal). */
    public static List<ItemStack> items(ServerLevel level, List<BlockPos> pedestals) {
        List<ItemStack> out = new ArrayList<>();
        for (BlockPos p : pedestals) {
            if (level.getBlockEntity(p) instanceof BlockEntityPedestal ped && !ped.getItem().isEmpty()) {
                out.add(ped.getItem());
            }
        }
        return out;
    }

    /**
     * The original's symmetry score: each pedestal +2, +1 more when it holds an item; a pedestal mirrored through the vat's
     * column takes 2 back, and 1 more when both hold items. Stabilisers (Thaumaturge's survey of skulls and other
     * {@code AltarStabiliser} blocks, about the matrix above the controller) lower it by their stability, and a lopsided one
     * raises it.
     */
    public static int symmetry(ServerLevel level, BlockPos controller, List<BlockPos> pedestals) {
        Set<BlockPos> set = new HashSet<>(pedestals);
        int score = 0;
        for (BlockPos p : pedestals) {
            ItemStack mine = stack(level, p);
            score += 2;
            if (!mine.isEmpty()) {
                score += 1;
            }
            BlockPos mirror = new BlockPos(2 * controller.getX() - p.getX(), p.getY(), 2 * controller.getZ() - p.getZ());
            if (set.contains(mirror)) {
                score -= 2;
                if (!mine.isEmpty() && !stack(level, mirror).isEmpty()) {
                    score -= 1;
                }
            }
        }
        float stab = InfusionStabilitySurvey.survey(level, controller.above()).stabilityReplenish();
        return score - (int) stab;
    }

    private static ItemStack stack(ServerLevel level, BlockPos p) {
        return level.getBlockEntity(p) instanceof BlockEntityPedestal ped ? ped.getItem() : ItemStack.EMPTY;
    }

    // ------------------------------------------------------------------ persistence

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putString("Recipe", recipe.toString());
        t.putIntArray("Remaining", remaining.stream().mapToInt(Integer::intValue).toArray());
        ListTag list = new ListTag();
        aspects.forEach((k, v) -> {
            CompoundTag c = new CompoundTag();
            c.putString("aspect", k.location().toString());
            c.putInt("amount", v);
            list.add(c);
        });
        t.put("Aspects", list);
        t.putShort("Instability", (short) instability);
        t.putInt("RecipeInstability", recipeInstability);
        t.putInt("Cycle", cycle);
        t.putInt("CraftCount", craftCount);
        t.putInt("ItemCount", itemCount);
        t.putBoolean("Self", self);
        t.putBoolean("PlayerRitual", playerRitual);
        if (playerId != null) {
            t.putUUID("Player", playerId);
        }
        if (starter != null) {
            t.putUUID("Starter", starter);
        }
        return t;
    }

    @Nullable
    public static VatRitual load(CompoundTag t) {
        ResourceLocation id = ResourceLocation.tryParse(t.getString("Recipe"));
        if (id == null) {
            return null;
        }
        VatRitual r = new VatRitual(id);
        for (int i : t.getIntArray("Remaining")) {
            r.remaining.add(i);
        }
        ListTag list = t.getList("Aspects", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            ResourceLocation a = ResourceLocation.tryParse(c.getString("aspect"));
            if (a != null && c.getInt("amount") > 0) {
                r.aspects.put(ResourceKey.create(IAspect.REGISTRY_KEY, a), c.getInt("amount"));
            }
        }
        r.instability = t.getShort("Instability");
        r.recipeInstability = t.getInt("RecipeInstability");
        r.cycle = t.getInt("Cycle");
        r.craftCount = t.getInt("CraftCount");
        r.itemCount = t.getInt("ItemCount");
        r.self = t.getBoolean("Self");
        r.playerRitual = t.getBoolean("PlayerRitual");
        r.playerId = t.hasUUID("Player") ? t.getUUID("Player") : null;
        r.starter = t.hasUUID("Starter") ? t.getUUID("Starter") : null;
        return r;
    }
}
