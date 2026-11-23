package dev.movingcastle.thaumichorizons.vat;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.content.wands.ItemWand;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.registry.THVat;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Forming, finding and unmaking the vat (original {@code fitVat}/{@code replaceVat}/{@code killMe}). The shape is 3 wide, 4
 * tall, 3 deep: bottom layer a Greatwood plank ring round an Alchemical Construct, two glass rings round a source of water,
 * top layer as the bottom. A wand struck on any glass, planks or construct of the shape (research {@code healing_vat}, 50
 * aqua, terra and ordo of vis) turns it into the vat. Breaking any part reverts every part to raw blocks.
 */
@EventBusSubscriber(modid = ThaumicHorizons.MODID)
public final class VatStructure {
    public static final ResourceLocation HEALING_VAT = ThaumicHorizons.id("healing_vat");
    public static final ResourceLocation INCARNATION_VAT = ThaumicHorizons.id("incarnation_vat");
    /** Footprint relative to the controller (top centre): x,z -1..1, y -3..0. */
    private static boolean collapsing;

    private VatStructure() {
    }

    /** The original's WATER50 EARTH50 ORDER50 vis, in centivis as Concilium pays TC4 wand vis. */
    public static Map<ResourceKey<IAspect>, Integer> cost() {
        return Map.of(TTAspects.AQUA, 5000, TTAspects.TERRA, 5000, TTAspects.ORDO, 5000);
    }

    // ------------------------------------------------------------------ blueprint

    private static boolean planks(BlockState s) {
        return s.is(TTBlocks.PLANK_GREATWOOD.get());
    }

    private static boolean construct(BlockState s) {
        return s.is(TTBlocks.ALCHEMICAL_CONSTRUCT.get());
    }

    private static boolean glass(BlockState s) {
        return s.is(Tags.Blocks.GLASS_BLOCKS_COLORLESS);
    }

    private static boolean sourceWater(BlockState s) {
        return s.is(Blocks.WATER) && s.getFluidState().isSource();
    }

    private static boolean clickable(BlockState s) {
        return planks(s) || construct(s) || glass(s);
    }

    /** Whether the raw blocks of the vat stand with their minimum corner at {@code o}. */
    public static boolean fits(Level level, BlockPos o) {
        for (int dy = 0; dy < 4; dy++) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    BlockState s = level.getBlockState(o.offset(dx, dy, dz));
                    boolean centre = dx == 1 && dz == 1;
                    boolean ok;
                    if (dy == 0 || dy == 3) {
                        ok = centre ? construct(s) : planks(s);
                    } else {
                        ok = centre ? sourceWater(s) : glass(s);
                    }
                    if (!ok) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** The minimum corner of a fitting vat containing {@code click}, or null. */
    @Nullable
    public static BlockPos findFit(Level level, BlockPos click) {
        for (int x = click.getX() - 2; x <= click.getX(); x++) {
            for (int y = click.getY() - 3; y <= click.getY(); y++) {
                for (int z = click.getZ() - 2; z <= click.getZ(); z++) {
                    BlockPos o = new BlockPos(x, y, z);
                    if (fits(level, o)) {
                        return o;
                    }
                }
            }
        }
        return null;
    }

    private static BlockState formed(int dx, int dy, int dz) {
        boolean centre = dx == 1 && dz == 1;
        if (dy == 1 || dy == 2) {
            return centre ? THVat.VAT_INTERIOR.get().defaultBlockState() : THVat.VAT.get().defaultBlockState()
                    .setValue(VatBlock.UPPER, dy == 2).setValue(VatBlock.SLOT, VatSlot.of(dx - 1, dz - 1));
        }
        VatRole role;
        if (dy == 3) {
            role = centre ? VatRole.CONTROLLER : VatRole.SHELL;
        } else if (centre) {
            role = VatRole.BASE_CENTRE;
        } else if (dx == 1 || dz == 1) {
            role = VatRole.CONNECTOR;
        } else {
            role = VatRole.SHELL;
        }
        return THVat.VAT_SOLID.get().defaultBlockState().setValue(VatSolidBlock.ROLE, role)
                .setValue(VatSolidBlock.SLOT, VatSlot.of(dx - 1, dz - 1)).setValue(VatSolidBlock.LOW, dy == 0);
    }

    private static BlockState raw(int dx, int dy, int dz) {
        boolean centre = dx == 1 && dz == 1;
        if (dy == 1 || dy == 2) {
            return centre ? Blocks.WATER.defaultBlockState() : Blocks.GLASS.defaultBlockState();
        }
        return centre ? TTBlocks.ALCHEMICAL_CONSTRUCT.get().defaultBlockState() : TTBlocks.PLANK_GREATWOOD.get().defaultBlockState();
    }

    /** Replace the raw blocks with the vat. */
    public static void form(ServerLevel level, BlockPos o) {
        for (int dy = 0; dy < 4; dy++) {
            for (int dx = 0; dx < 3; dx++) {
                for (int dz = 0; dz < 3; dz++) {
                    level.setBlock(o.offset(dx, dy, dz), formed(dx, dy, dz), Block.UPDATE_ALL);
                }
            }
        }
        level.playSound(null, o.offset(1, 2, 1), TTSounds.WAND.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
    }

    // ------------------------------------------------------------------ finding

    /** The controller whose vat contains {@code pos}, or null. */
    @Nullable
    public static BlockPos findController(Level level, BlockPos pos) {
        for (int y = pos.getY(); y <= pos.getY() + 3; y++) {
            for (int x = pos.getX() - 1; x <= pos.getX() + 1; x++) {
                for (int z = pos.getZ() - 1; z <= pos.getZ() + 1; z++) {
                    BlockPos c = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(c);
                    if (s.is(THVat.VAT_SOLID.get()) && s.getValue(VatSolidBlock.ROLE) == VatRole.CONTROLLER) {
                        return c;
                    }
                }
            }
        }
        return null;
    }

    @Nullable
    public static VatBlockEntity controller(Level level, BlockPos pos) {
        BlockPos c = findController(level, pos);
        return c != null && level.getBlockEntity(c) instanceof VatBlockEntity be ? be : null;
    }

    /** The four bottom edge-centre inlet positions of the vat under {@code controller}. */
    public static BlockPos[] inlets(BlockPos controller) {
        BlockPos b = controller.below(3);
        return new BlockPos[]{b.east(), b.west(), b.north(), b.south()};
    }

    // ------------------------------------------------------------------ wand formation

    @SubscribeEvent
    public static void onWand(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ItemWand) || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockPos click = event.getPos();
        if (!clickable(level.getBlockState(click))) {
            return;
        }
        BlockPos o = findFit(level, click);
        if (o == null || !PlayerResearchAccess.of(player).hasCompleted(HEALING_VAT)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!WandVisHelper.payCosts(stack, player, cost(), true, true)) {
            player.displayClientMessage(Component.translatable("message.thaumichorizons.vat_no_vis"), true);
            return;
        }
        form(level, o);
    }

    // ------------------------------------------------------------------ breaking

    /** Called from every vat block's onRemove: any part going away unmakes the whole vat. */
    public static void partRemoved(Level level, BlockPos pos, BlockState old, BlockState now) {
        if (level.isClientSide() || collapsing || old.is(now.getBlock())) {
            return;
        }
        BlockPos c;
        if (old.is(THVat.VAT_SOLID.get()) && old.getValue(VatSolidBlock.ROLE) == VatRole.CONTROLLER) {
            c = pos;
        } else {
            c = findController(level, pos);
        }
        if (c == null || !(level instanceof ServerLevel server)) {
            return;
        }
        collapse(server, c);
    }

    /** Kill the occupant, drop the reagents and rebuild the 3x4x3 as raw blocks. */
    public static void collapse(ServerLevel level, BlockPos controller) {
        if (collapsing) {
            return;
        }
        collapsing = true;
        try {
            if (level.getBlockEntity(controller) instanceof VatBlockEntity be) {
                be.killSubject(level);
                be.dropContents(level);
            }
            BlockPos o = controller.offset(-1, -3, -1);
            for (int dy = 0; dy < 4; dy++) {
                for (int dx = 0; dx < 3; dx++) {
                    for (int dz = 0; dz < 3; dz++) {
                        level.setBlock(o.offset(dx, dy, dz), raw(dx, dy, dz), Block.UPDATE_ALL);
                    }
                }
            }
        } finally {
            collapsing = false;
        }
    }

    // ------------------------------------------------------------------ use

    public static InteractionResult activate(Level level, BlockPos pos, Player player, boolean direct) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        VatBlockEntity be = controller(level, pos);
        if (be == null) {
            return InteractionResult.PASS;
        }
        return be.activate((ServerPlayer) player, direct);
    }

    public static ItemInteractionResult activateWithItem(Level level, BlockPos pos, Player player, InteractionHand hand,
                                                         ItemStack stack, boolean direct) {
        if (!VatBlockEntity.isJar(stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.isClientSide()) {
            return ItemInteractionResult.SUCCESS;
        }
        VatBlockEntity be = controller(level, pos);
        if (be == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return be.useJar((ServerPlayer) player, hand, stack) ? ItemInteractionResult.SUCCESS
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
