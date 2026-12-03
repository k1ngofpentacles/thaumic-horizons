package dev.movingcastle.thaumichorizons.api.vat;

import dev.movingcastle.thaumichorizons.vat.RitualRecipe;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * A vat ritual whose subject is the player at the vat, supplied by another mod (for example Interstice's Signing). Register it with
 * {@link PlayerRituals#register}. The vat asks the registered rituals, in order, when a wand strikes the matrix over a standby vat
 * and no self-infusion matched. A player ritual runs with no instability at all, is aborted cleanly (no subject killed, the husk and
 * its infusions kept, drawn essentia and pulled items spent) when the matrix is removed or the player leaves, and {@link #finish} is
 * called once every component and aspect is in.
 */
public interface PlayerRitual {

    /** Whether this ritual takes the pedestal items for this player. */
    Start tryStart(ServerLevel level, ServerPlayer player, List<ItemStack> pedestalItems);

    /** True for this ritual's own recipe objects; the vat uses it to find the owner of a saved ritual's recipe. */
    boolean owns(RitualRecipe recipe);

    /** The ritual is complete and the vat has returned to standby; {@code player} is present and alive. */
    void finish(ServerLevel level, ServerPlayer player, RitualRecipe recipe);

    /** The answer of {@link #tryStart}. */
    sealed interface Start {
        /** Not this ritual's: the vat tries the next one. */
        static Start none() {
            return None.INSTANCE;
        }

        /** This ritual's, but the player lacks something (the ritual has already told them): the vat starts nothing. */
        static Start refused() {
            return Refused.INSTANCE;
        }

        /** This ritual's and ready: the vat runs this recipe. */
        static Start run(RecipeHolder<? extends RitualRecipe> holder) {
            return new Run(holder);
        }
    }

    /** See {@link Start#none()}. */
    final class None implements Start {
        static final None INSTANCE = new None();

        private None() {
        }
    }

    /** See {@link Start#refused()}. */
    final class Refused implements Start {
        static final Refused INSTANCE = new Refused();

        private Refused() {
        }
    }

    /** See {@link Start#run}. */
    record Run(RecipeHolder<? extends RitualRecipe> holder) implements Start {
    }
}
