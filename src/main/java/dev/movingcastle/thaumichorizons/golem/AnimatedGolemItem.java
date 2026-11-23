package dev.movingcastle.thaumichorizons.golem;

import dev.movingcastle.thaumichorizons.registry.THGolem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/** A permanent powder golem packed up by its owner (original {@code ItemGolemPlacer}): placing it brings the golem back as it was. */
public final class AnimatedGolemItem extends Item {
    public AnimatedGolemItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos at = context.getClickedPos().relative(context.getClickedFace());
        EntityPowderGolem golem = PowderGolems.unpack(level, context.getItemInHand(), player, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        if (golem == null) {
            return InteractionResult.FAIL;
        }
        if (!player.hasInfiniteMaterials()) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** The block the golem is made of, for the tooltip and the tint (null without data). Works on both sides. */
    public static BlockState blockOf(ItemStack stack) {
        CustomData data = stack.get(THGolem.GOLEM_DATA.get());
        if (data == null || !data.contains("block")) {
            return null;
        }
        return NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), data.copyTag().getCompound("block"));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BlockState state = blockOf(stack);
        if (state != null) {
            tooltip.add(state.getBlock().getName().withStyle(ChatFormatting.GRAY));
        }
    }
}
