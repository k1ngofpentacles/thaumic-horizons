package dev.movingcastle.thaumichorizons.planar.craft;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.wands.IWandVisStorage;
import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import com.leclowndu93150.thaumaturge.api.wands.WandVis;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumichorizons.registry.THCraft;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;

/**
 * The Crystalline Wand (original {@code ItemWandCastingDisposable}, rod and cap "crystal"): a host wand whose rod keeps its vis in a
 * <b>decrease-only</b> store, so no node, charger, bracelet or other refill ever adds to it. The original got the same effect by
 * returning a maximum of zero to callers that sniffed the stack trace. Capacity 250 per primal (the original's 25 000 centivis).
 * The wand is made full by the void craft of an Inert Crystal Wand and is spent for good.
 */
public final class CrystalWand {
    /** Vis per primal in the void craft's wand: 250 (the rod capacity), in centivis. */
    public static final int FULL_CENTIVIS = 250 * 100;

    /** The rod's vis store: reads the host component, writes only what does not raise any aspect. */
    public static final IWandVisStorage STORE = new IWandVisStorage() {
        @Override
        public WandVis getVis(ItemStack stack) {
            WandVis vis = stack.get(TTDataComponents.WAND_VIS.get());
            return vis != null ? vis : WandVis.EMPTY;
        }

        @Override
        public void setVis(ItemStack stack, WandVis vis) {
            WandVis next = decreaseOnly(getVis(stack), vis);
            stack.set(TTDataComponents.WAND_VIS.get(), next);
        }
    };

    private CrystalWand() {
    }

    /** Pure: for every aspect already held, the smaller of the held and the proposed amount; aspects not held stay out. */
    public static WandVis decreaseOnly(WandVis current, WandVis proposed) {
        Map<ResourceKey<IAspect>, Integer> out = new LinkedHashMap<>();
        for (Map.Entry<ResourceKey<IAspect>, Integer> e : current.centivis().entrySet()) {
            int n = Math.min(e.getValue(), proposed.amount(e.getKey()));
            if (n > 0) {
                out.put(e.getKey(), n);
            }
        }
        return new WandVis(out);
    }

    /** A new Crystalline Wand holding {@link #FULL_CENTIVIS} of each of the six primals (set directly: the store refuses to be raised). */
    public static ItemStack full() {
        ItemStack wand = ItemWand.create(TTItems.WAND.get(), THCraft.CRYSTAL_CAP.get(), THCraft.CRYSTAL_ROD.get(), false);
        WandVis vis = WandVis.EMPTY;
        for (ResourceKey<IAspect> primal : TTAspects.PRIMALS) {
            vis = vis.with(primal, FULL_CENTIVIS);
        }
        wand.set(TTDataComponents.WAND_VIS.get(), vis);
        return wand;
    }

    /** A new Crystalline Wand with no vis (the creative tab shows the full one; this is for the tests). */
    public static ItemStack empty() {
        return ItemWand.create(TTItems.WAND.get(), THCraft.CRYSTAL_CAP.get(), THCraft.CRYSTAL_ROD.get(), false);
    }
}
