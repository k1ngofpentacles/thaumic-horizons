package dev.movingcastle.thaumichorizons.item;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** A creature's blood (original {@code ItemSyringeBloodSample}): the shared CRITTER component carries the entity data. */
public class BloodSampleItem extends Item {
    public BloodSampleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        CustomData data = stack.get(THDataComponents.CRITTER.get());
        Component base = Component.translatable("item." + ThaumicHorizons.MODID + ".blood_sample");
        if (data == null || !data.contains("th_name")) {
            return base.copy().append(": ").append(Component.translatable(ThaumicHorizons.MODID + ".tooltip.blood_sample.invalid"));
        }
        return base.copy().append(": " + data.copyTag().getString("th_name"));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        // Original: the essentia a clone costs, victus 4 (creature-infusion costs join in H2).
        tooltip.add(Component.translatable(ThaumicHorizons.MODID + ".tooltip.blood_sample.clone").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Victus 4").withStyle(ChatFormatting.DARK_AQUA));
    }
}
