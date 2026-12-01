package dev.movingcastle.thaumichorizons.item;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.IItemEssentia;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Read-only aspect view of a wisp essence for the host's aspect index (capability {@code EssentiaCapabilities.CONTAINER}): the original's
 * container list (the wisp's aspect, 2) plus the fixed object tag {@code auram 2}, so an essence of X reads {@code X 2, auram 2}
 * ({@code auram 4} for auram). Ignored by the host unless the stack carries the component.
 */
public record WispEssenceAspects(ItemStack stack) implements IItemEssentia {
    private static final int AURAM_TAG = 2;

    @Override
    public AspectList getAspects() {
        AspectInstance held = stack.get(THDataComponents.WISP_ASPECT.get());
        if (held == null) {
            return AspectList.EMPTY;
        }
        AspectList list = AspectList.of(held);
        Holder<IAspect> auram = auramLike(held.aspect());
        return auram == null ? list : list.add(auram, AURAM_TAG);
    }

    /** The auram holder from the same registry instance as {@code sample} (server or client side). */
    private static Holder<IAspect> auramLike(Holder<IAspect> sample) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            Holder<IAspect> a = Aspects.resolve(server.registryAccess(), TTAspects.AURAM);
            var key = sample.unwrapKey().orElse(null);
            Holder<IAspect> s = key == null ? null : Aspects.resolve(server.registryAccess(), key);
            if (a != null && s == sample) {
                return a;
            }
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            RegistryAccess access = ClientAccess.registries();
            return access == null ? null : Aspects.resolve(access, TTAspects.AURAM);
        }
        return null;
    }

    @Override
    public void setAspects(AspectList aspects) {
    }

    /** Isolated so the client class is only loaded on the client. */
    private static final class ClientAccess {
        static RegistryAccess registries() {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return level == null ? null : level.registryAccess();
        }
    }
}
