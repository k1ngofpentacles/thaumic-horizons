package dev.movingcastle.thaumichorizons.client.golem;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.golem.AnimatedGolemItem;
import dev.movingcastle.thaumichorizons.registry.THGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** Client registration of the powder golem (self-registering, so the shared client class stays untouched). */
@EventBusSubscriber(modid = ThaumicHorizons.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GolemClient {
    private GolemClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(THGolem.POWDER_GOLEM.get(), PowderGolemRenderer::new);
    }

    /** The Animated Golem's grey icon takes the block's map colour (original: {@code func_82790_a}). */
    @SubscribeEvent
    public static void itemColours(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            BlockState state = AnimatedGolemItem.blockOf(stack);
            return tintIndex == 0 && state != null ? 0xFF000000 | state.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col : 0xFFFFFFFF;
        }, THGolem.ANIMATED_GOLEM.get());
    }
}
