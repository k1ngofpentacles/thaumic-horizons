package dev.movingcastle.thaumichorizons.lens;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** One arcane lens (original {@code ItemLensFire} and its siblings). It does nothing alone: the lens wheel (or a Lens Case) sockets it into goggles. */
public final class LensItem extends Item {
    private final LensType type;

    public LensItem(Properties properties, LensType type) {
        super(properties);
        this.type = type;
    }

    public LensType type() {
        return this.type;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.thaumichorizons.lens.hint").withStyle(ChatFormatting.GRAY));
    }
}
