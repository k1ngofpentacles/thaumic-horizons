package dev.movingcastle.thaumichorizons.lens;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * The Lens Case (original {@code ItemLensCase}): a belt item (Curios {@code belt}) holding 18 lenses. Right-click opens its menu from a
 * hand, as the original did; a case on the belt is not opened but its lenses are used by the lens wheel.
 */
public final class LensCaseItem extends Item implements ICurioItem {
    public LensCaseItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.openMenu(new MenuProvider() {
                @Override
                public Component getDisplayName() {
                    return stack.getHoverName();
                }

                @Override
                public AbstractContainerMenu createMenu(int id, Inventory inventory, Player p) {
                    return new LensCaseMenu(id, inventory, hand);
                }
            }, buf -> buf.writeVarInt(hand.ordinal()));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        NonNullList<ItemStack> contents = LensCases.read(stack);
        int n = 0;
        for (ItemStack s : contents) {
            if (!s.isEmpty()) {
                n++;
            }
        }
        tooltip.add(Component.translatable("item.thaumichorizons.lens_case.count", n, LensCases.SLOTS).withStyle(ChatFormatting.GRAY));
    }
}
