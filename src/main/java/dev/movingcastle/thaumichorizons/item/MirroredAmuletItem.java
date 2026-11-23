package dev.movingcastle.thaumichorizons.item;

import com.leclowndu93150.thaumaturge.content.device.mirror.BlockEntityMirror;
import com.leclowndu93150.thaumaturge.content.device.mirror.BlockMirror;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

/**
 * The Mirrored Amulet (original {@code ItemAmuletMirror}): a Curios necklace linked to a Magic Mirror by right-clicking one, as a hand
 * mirror is (it stores the same {@code MIRROR_LINK}). On its wearer's death everything they carry goes through the link
 * ({@link dev.movingcastle.thaumichorizons.soul.SoulDeath#runAmulet}).
 */
public final class MirroredAmuletItem extends Item implements ICurioItem {
    public MirroredAmuletItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (!(level.getBlockState(pos).getBlock() instanceof BlockMirror clicked) || clicked.isEssentia() || player == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            player.swing(context.getHand());
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof BlockEntityMirror) {
            stack.set(TTDataComponents.MIRROR_LINK.get(), GlobalPos.of(level.dimension(), pos));
            level.playSound(null, pos, TTSounds.JAR.get(), SoundSource.BLOCKS, 1.0F, 2.0F);
            player.sendSystemMessage(Component.translatable("message.thaumaturge.hand_mirror.linked"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.has(TTDataComponents.MIRROR_LINK.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        GlobalPos link = stack.get(TTDataComponents.MIRROR_LINK.get());
        if (link != null) {
            tooltip.add(Component.translatable("tooltip.thaumaturge.mirror.linked_to", link.pos().getX(), link.pos().getY(),
                    link.pos().getZ(), link.dimension().location().toString()));
        }
    }
}
