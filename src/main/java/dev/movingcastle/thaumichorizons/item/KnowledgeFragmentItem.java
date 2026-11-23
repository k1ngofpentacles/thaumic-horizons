package dev.movingcastle.thaumichorizons.item;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.research.pool.AspectPools;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Knowledge Fragment (original Thaumcraft {@code itemResource} 9, written by the Inspiratron): using it gives one or two of each
 * primal aspect to the player's pool. Thaumaturge has no such item, so Horizons carries its own.
 */
public final class KnowledgeFragmentItem extends Item {
    public KnowledgeFragmentItem(Properties properties) {
        super(properties);
    }

    /** Grants 1 to 2 of every primal; returns the total the pool took (the pool refuses past its cap). */
    public static int grant(ServerPlayer player) {
        int total = 0;
        for (ResourceKey<com.leclowndu93150.thaumaturge.api.aspect.IAspect> key : TTAspects.PRIMALS) {
            total += AspectPools.grant(player, Aspects.resolve(player.level(), key), 1 + player.getRandom().nextInt(2));
        }
        return total;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer server)) {
            return InteractionResultHolder.success(stack);
        }
        if (grant(server) <= 0) {
            server.displayClientMessage(Component.translatable("thaumichorizons.fragment.full").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), true);
            return InteractionResultHolder.fail(stack);
        }
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, false);
    }
}
