package dev.movingcastle.thaumichorizons.registry;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.planar.VoidCraft;
import dev.movingcastle.thaumichorizons.planar.craft.CrystalWand;
import dev.movingcastle.thaumichorizons.planar.craft.CrystalWandCraft;
import dev.movingcastle.thaumichorizons.planar.craft.PuttyCraft;
import dev.movingcastle.thaumichorizons.planar.craft.VoidlingCraft;
import dev.movingcastle.thaumichorizons.planar.craft.WispCraft;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * H7-5 (void-craft products): Void Putty, the Inert Crystal Wand, the crystal rod and cap of the Crystalline Wand, and the four void-craft
 * handlers (registered after the pocket-plane pearl's). The putty repair recipe serializer is in {@link THRecipes}.
 */
public final class THCraft {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ThaumicHorizons.MODID);
    public static final DeferredRegister<WandRod> RODS = DeferredRegister.create(WandRod.REGISTRY_KEY, ThaumicHorizons.MODID);
    public static final DeferredRegister<WandCap> CAPS = DeferredRegister.create(WandCap.REGISTRY_KEY, ThaumicHorizons.MODID);

    public static final DeferredItem<Item> VOID_PUTTY = ITEMS.register("void_putty", () -> new Item(new Item.Properties()));
    /** Plain item (original {@code itemCrystalWand}); thrown into a stable rift it comes out as the full Crystalline Wand. */
    public static final DeferredItem<Item> INERT_CRYSTAL_WAND = ITEMS.register("inert_crystal_wand", () -> new Item(new Item.Properties().stacksTo(1)));

    /** Capacity 250 (x100 = the original's 25 000 cV), no assembly research, a decrease-only vis store. */
    public static final DeferredHolder<WandRod, WandRod> CRYSTAL_ROD = RODS.register("crystal", () -> new WandRod(250, 1,
            ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "textures/models/wand_rod_crystal.png"), null, false, false, false, null,
            CrystalWand.STORE));
    /** The original's "disposable" cap: discount 0.9. */
    public static final DeferredHolder<WandCap, WandCap> CRYSTAL_CAP = CAPS.register("crystal", () -> new WandCap(0.9F, List.of(), 0.0F, 1,
            ResourceLocation.fromNamespaceAndPath(ThaumicHorizons.MODID, "textures/models/wand_cap_crystal.png")));

    private THCraft() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        RODS.register(modBus);
        CAPS.register(modBus);
        modBus.addListener(THCraft::tab);
        VoidCraft.register(PuttyCraft.INSTANCE);
        VoidCraft.register(WispCraft.INSTANCE);
        VoidCraft.register(CrystalWandCraft.INSTANCE);
        VoidCraft.register(VoidlingCraft.INSTANCE);
    }

    private static void tab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(THCreativeTabs.MAIN.getKey())) {
            event.accept(VOID_PUTTY.get());
            event.accept(INERT_CRYSTAL_WAND.get());
            event.accept(CrystalWand.full());
        }
    }
}
