package dev.movingcastle.thaumichorizons.jar;

import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;

/** The jar as an item: stack size 1; named "Jarred &lt;creature&gt;", "Jarred Soul" (H2) or "Stasis Jar" without data. */
public final class SoulJarItem extends BlockItem {
    public SoulJarItem(Block block, Properties properties) {
        super(block, properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        CustomData data = stack.get(THDataComponents.CRITTER.get());
        if (data != null) {
            CompoundTag tag = data.copyTag();
            if (tag.getBoolean(Jars.SOUL)) {
                if (tag.contains(dev.movingcastle.thaumichorizons.soul.Souls.VILLAGER_TYPE)) {
                    var id = net.minecraft.resources.ResourceLocation.tryParse(tag.getString(dev.movingcastle.thaumichorizons.soul.Souls.VILLAGER_TYPE));
                    if (id != null) {
                        return Component.translatable("item.thaumichorizons.soul_jar.soul_named",
                                dev.movingcastle.thaumichorizons.soul.Souls.professionName(id));
                    }
                }
                return Component.translatable("item.thaumichorizons.soul_jar.soul");
            }
            if (tag.contains(Jars.NAME)) {
                return Component.translatable("item.thaumichorizons.soul_jar.jarred", tag.getString(Jars.NAME));
            }
        }
        return super.getName(stack);
    }
}
