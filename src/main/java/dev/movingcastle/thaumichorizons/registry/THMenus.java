package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.menu.SeroconverterMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ThaumicHorizons.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<SeroconverterMenu>> SEROCONVERTER =
            MENUS.register("seroconverter", () -> IMenuTypeExtension.create(SeroconverterMenu::new));

    public static final DeferredHolder<MenuType<?>, MenuType<dev.movingcastle.thaumichorizons.soul.SoulSieveMenu>> SOUL_SIEVE =
            MENUS.register("soul_sieve", () -> IMenuTypeExtension.create(dev.movingcastle.thaumichorizons.soul.SoulSieveMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<dev.movingcastle.thaumichorizons.soul.InspiratronMenu>> INSPIRATRON =
            MENUS.register("inspiratron", () -> IMenuTypeExtension.create(dev.movingcastle.thaumichorizons.soul.InspiratronMenu::new));

    /** Morphic Fingers: an arcane workbench that stores nothing (H4). */
    public static final DeferredHolder<MenuType<?>, MenuType<dev.movingcastle.thaumichorizons.self.FingersMenu>> FINGERS =
            MENUS.register("fingers", () -> new MenuType<>(dev.movingcastle.thaumichorizons.self.FingersMenu::new,
                    net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS));

    private THMenus() {
    }
}
