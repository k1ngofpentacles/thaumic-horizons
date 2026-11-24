package dev.movingcastle.thaumichorizons.planar.gate;

import dev.movingcastle.thaumichorizons.planar.RiftBlock;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.plane.PlanePlan;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneData;
import dev.movingcastle.thaumichorizons.planar.plane.PlaneRecord;
import dev.movingcastle.thaumichorizons.registry.THDataComponents;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntFunction;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Blank Planar Keystone / Planar Keystone (original {@code ItemKeystone}): one item, named and tinted by its {@link PlaneKey} component. Used on a
 * plane's exit vortex inside the pocket dimension, a blank keystone takes that plane's id, name and colour.
 */
public final class KeystoneItem extends Item {
    public KeystoneItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static PlaneKey keyOf(ItemStack stack) {
        return stack.get(THDataComponents.PLANE_KEY.get());
    }

    public static ItemStack imprinted(PlaneKey key) {
        ItemStack s = new ItemStack(dev.movingcastle.thaumichorizons.registry.THPlanarGate.KEYSTONE.get());
        s.set(THDataComponents.PLANE_KEY.get(), key);
        return s;
    }

    @Override
    public String getDescriptionId(ItemStack stack) {
        return keyOf(stack) == null ? this.getDescriptionId() + ".blank" : this.getDescriptionId();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PlaneKey key = keyOf(stack);
        if (key != null) {
            tooltip.add(Component.literal(key.name()).withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltip, flag);
    }

    /** Pure: the plane whose exit vortex stands at {@code pos}, when {@code dim} is the pocket dimension; empty for every other block or place. */
    public static OptionalInt exitPlane(ResourceKey<Level> dim, BlockState state, BlockPos pos, IntFunction<PlaneRecord> planes) {
        if (!dim.equals(RiftBlockEntity.POCKET) || !(state.getBlock() instanceof RiftBlock)) {
            return OptionalInt.empty();
        }
        PlaneRecord rec = planes.apply(PlaneRecord.idAtZ(pos.getZ()));
        if (rec == null || !PlanePlan.of(rec).exitPos().equals(pos)) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(rec.id());
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (keyOf(stack) != null || !(context.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.PASS;
        }
        PlaneData data = PlaneData.get(level.getServer());
        OptionalInt plane = exitPlane(level.dimension(), level.getBlockState(context.getClickedPos()), context.getClickedPos(), data::get);
        if (plane.isEmpty()) {
            return InteractionResult.PASS;
        }
        stack.set(THDataComponents.PLANE_KEY.get(), PlaneKey.of(data.get(plane.getAsInt())));
        return InteractionResult.SUCCESS;
    }
}
