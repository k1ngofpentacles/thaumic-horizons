package dev.movingcastle.thaumichorizons;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Horizons' recipes, research and item data use Forbidden Magic's {@code forbiddenmagic:corpus} aspect (TC4's flesh) but
 * do not require Forbidden Magic. Without it this built-in datapack defines the aspect. It cannot live at
 * {@code data/forbiddenmagic/} in our jar: datapacks override by path, so it would shadow Forbidden Magic's own copy.
 * The pack is offered only when Forbidden Magic is absent. The path is written by {@code tools/gen_all.py}.
 */
public final class THCorpusFallback {
    private static final String PACK = "packs/corpus_fallback";

    private THCorpusFallback() {
    }

    public static void register(IEventBus modBus) {
        if (!ModList.get().isLoaded("forbiddenmagic")) {
            modBus.addListener(THCorpusFallback::onAddPackFinders);
        }
    }

    private static void onAddPackFinders(AddPackFindersEvent event) {
        event.addPackFinders(ThaumicHorizons.id(PACK), PackType.SERVER_DATA,
                Component.literal("Thaumic Horizons: corpus fallback"), PackSource.BUILT_IN, true, Pack.Position.TOP);
    }
}
