package dev.movingcastle.thaumichorizons.item;

import com.leclowndu93150.thaumaturge.api.aspect.AspectComponents;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import dev.movingcastle.thaumichorizons.registry.THPlanar;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Wisp essence (original Thaumcraft 4 {@code ItemWispEssence}, which Thaumaturge lacks): one item holding one aspect, dropped by wisps
 * of that aspect, tinted by the aspect's colour. Used by the Planar Conduit (any aspect) and the Ethereal Shard (the whole stack of one
 * aspect adds capacity). The original stored the aspect as a 2-point list; here the component keeps the same 2 points (see {@link WispEssenceAspects}, which adds the original auram 2 tag) and the stack
 * count is the quantity.
 */
public final class WispEssenceItem extends Item {
    public WispEssenceItem(Properties properties) {
        super(properties);
    }

    /** A stack of {@code count} wisp essences of {@code aspect}. */
    public static ItemStack of(Holder<IAspect> aspect, int count) {
        ItemStack stack = new ItemStack(THPlanar.WISP_ESSENCE.get(), count);
        stack.set(THDataComponents.WISP_ASPECT.get(), new AspectInstance(aspect, 2));
        return stack;
    }

    @Nullable
    public static Holder<IAspect> aspectOf(ItemStack stack) {
        AspectInstance instance = stack.get(THDataComponents.WISP_ASPECT.get());
        return instance == null ? null : instance.aspect();
    }

    public static int colorOf(ItemStack stack) {
        Holder<IAspect> aspect = aspectOf(stack);
        return aspect == null ? 0xFFFFFF : aspect.value().color();
    }

    @Override
    public Component getName(ItemStack stack) {
        Holder<IAspect> aspect = aspectOf(stack);
        return aspect == null ? Component.translatable("item.thaumichorizons.wisp_essence.unknown")
                : Component.translatable("item.thaumichorizons.wisp_essence", AspectComponents.name(aspect));
    }
}
