package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ThaumicHorizons.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + ThaumicHorizons.MODID))
            .icon(() -> new ItemStack(THItems.EGG_INCUBATED.get()))
            .displayItems((params, out) -> THItems.ITEMS.getEntries().stream()
                    .filter(item -> item != THItems.BLOOD_SAMPLE && item != THItems.INJECTION && item != THItems.SOUL_JAR)   // made in play, as the original
                    .forEach(item -> out.accept(item.get())))
            .build());

    private THCreativeTabs() {
    }
}
