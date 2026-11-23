package dev.movingcastle.thaumichorizons.self;

import com.leclowndu93150.thaumaturge.api.aspect.AspectList;
import com.leclowndu93150.thaumaturge.api.recipe.ArcaneCraftingTransaction;
import com.leclowndu93150.thaumaturge.api.recipe.ArcaneWorkbenchContext;
import com.leclowndu93150.thaumaturge.api.recipe.IArcaneCraftingStore;
import com.leclowndu93150.thaumaturge.api.transaction.Transaction;
import com.leclowndu93150.thaumaturge.content.recipe.workbench.ArcaneCraftingInput;
import com.leclowndu93150.thaumaturge.content.research.ResearchProgressionEvents;
import com.leclowndu93150.thaumaturge.content.workbench.InventoryArcaneWorkbench;
import com.leclowndu93150.thaumaturge.content.workbench.MenuArcaneWorkbench;
import com.leclowndu93150.thaumaturge.content.workbench.SlotCrystalEssentia;
import com.leclowndu93150.thaumaturge.content.workbench.SlotWorkbenchWand;
import com.leclowndu93150.thaumaturge.content.workbench.WorkbenchCraftingStore;
import dev.movingcastle.thaumichorizons.registry.THMenus;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * Morphic Fingers (original {@code ContainerFingers}): an arcane workbench held in the palm. The same 3x3 grid, wand slot and six
 * crystal slots as Thaumaturge's workbench (same screen texture), but no block and no aura: a "virtual" workbench that pays from the
 * wand and the crystals only. It keeps nothing: whatever is in it goes back to the player when it closes. Vanilla recipes work too.
 * Deviation: shift-clicking the result crafts once, not to the limit.
 */
public final class FingersMenu extends AbstractContainerMenu {
    public static final int RESULT_SLOT = 0;
    public static final int CRAFT_START = 1;
    public static final int WAND_SLOT = 16;
    public static final int PLAYER_START = 17;
    public static final int PLAYER_END = 53;

    private final InventoryArcaneWorkbench grid = new InventoryArcaneWorkbench();
    private final ResultContainer result = new ResultContainer();
    private final Player player;
    private final Runnable onChange;
    private boolean arcane;

    public FingersMenu(int id, Inventory inventory) {
        super(THMenus.FINGERS.get(), id);
        this.player = inventory.player;
        this.onChange = () -> slotsChanged(grid);
        addSlot(new ResultSlot(result, 160, 64));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(grid, col + row * 3, 41 + col * 23, 41 + row * 23));
            }
        }
        for (int i = 0; i < MenuArcaneWorkbench.PRIMAL_ORDER.size(); i++) {
            addSlot(new SlotCrystalEssentia(grid, InventoryArcaneWorkbench.CRAFTING_SLOTS + i, MenuArcaneWorkbench.CRYSTAL_X[i],
                    MenuArcaneWorkbench.CRYSTAL_Y[i], MenuArcaneWorkbench.PRIMAL_ORDER.get(i)));
        }
        addSlot(new SlotWorkbenchWand(grid, InventoryArcaneWorkbench.WAND_SLOT, 160, 100));
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 16 + col * 18, 151 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 16 + col * 18, 209));
        }
        grid.addChangedListener(onChange);
        slotsChanged(grid);
    }

    public InventoryArcaneWorkbench grid() {
        return grid;
    }

    public ItemStack resultStack() {
        return result.getItem(0);
    }

    // ------------------------------------------------------------------ result

    @Override
    public void slotsChanged(Container container) {
        if (container == grid && player instanceof ServerPlayer sp) {
            updateResult(sp);
        }
    }

    private ArcaneWorkbenchContext context(ServerPlayer sp) {
        UUID host = UUID.nameUUIDFromBytes(("thaumichorizons:fingers:" + sp.getUUID()).getBytes(StandardCharsets.UTF_8));
        return ArcaneWorkbenchContext.virtual(sp, host, sp.getUUID());
    }

    private void updateResult(ServerPlayer sp) {
        ServerLevel level = sp.serverLevel();
        ItemStack out = ItemStack.EMPTY;
        RecipeHolder<CraftingRecipe> used = null;
        arcane = false;
        ArcaneCraftingTransaction.Result preview = ArcaneCraftingTransaction.preview(context(sp), sp, grid.asArcaneCraftInput().withPlayer(sp));
        if (preview.successful()) {
            out = preview.output();
            arcane = true;
        }
        if (out.isEmpty()) {
            CraftingInput input = grid.asCraftInput();
            Optional<RecipeHolder<CraftingRecipe>> vanilla = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            if (vanilla.isPresent()) {
                out = vanilla.get().value().assemble(input, level.registryAccess());
                used = vanilla.get();
            }
        }
        result.setRecipeUsed(used);
        result.setItem(0, out);
    }

    /** Takes one craft out of the grid and returns what came out (empty when it fails). Server only. */
    private ItemStack takeCraft() {
        if (!(player instanceof ServerPlayer sp)) {
            return ItemStack.EMPTY;
        }
        ItemStack shown = result.getItem(0);
        if (shown.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack crafted = arcane ? craftArcane(sp, shown.copy()) : craftVanilla(sp, shown.copy());
        if (crafted.isEmpty()) {
            updateResult(sp);
        }
        return crafted;
    }

    private ItemStack craftArcane(ServerPlayer sp, ItemStack expected) {
        ArcaneCraftingInput.Positioned positioned = grid.asPositionedArcaneCraftInput();
        ArcaneCraftingInput input = positioned.input().withPlayer(sp);
        WorkbenchCraftingStore store = new WorkbenchCraftingStore(grid, sp, positioned.left(), positioned.top(), input.width(), input.height());
        try (Transaction transaction = Transaction.openRoot()) {
            ArcaneCraftingTransaction.Result res = ArcaneCraftingTransaction.craft(context(sp), sp, input, store, transaction);
            if (!res.successful() || !ItemStack.matches(res.output(), expected)) {
                return ItemStack.EMPTY;
            }
            transaction.commit();
            ResearchProgressionEvents.recordCrafted(sp, res.output());
            return res.output();
        }
    }

    private ItemStack craftVanilla(ServerPlayer sp, ItemStack expected) {
        RecipeHolder<?> used = result.getRecipeUsed();
        ServerLevel level = sp.serverLevel();
        if (used == null || !(used.value() instanceof CraftingRecipe recipe)) {
            return ItemStack.EMPTY;
        }
        CraftingInput.Positioned positioned = grid.asPositionedCraftInput();
        CraftingInput input = positioned.input();
        if (!recipe.matches(input, level)) {
            return ItemStack.EMPTY;
        }
        ItemStack output = recipe.assemble(input, level.registryAccess());
        if (!ItemStack.matches(output, expected)) {
            return ItemStack.EMPTY;
        }
        WorkbenchCraftingStore store = new WorkbenchCraftingStore(grid, sp, positioned.left(), positioned.top(), input.width(), input.height());
        IArcaneCraftingStore.Consumption consumption = new IArcaneCraftingStore.Consumption(input.items(), recipe.getRemainingItems(input),
                AspectList.EMPTY, grid.wandStack());
        try (Transaction transaction = Transaction.openRoot()) {
            if (!store.consume(consumption, transaction)) {
                return ItemStack.EMPTY;
            }
            transaction.commit();
        }
        ResearchProgressionEvents.recordCrafted(sp, output);
        return output;
    }

    private final class ResultSlot extends Slot {
        ResultSlot(Container container, int x, int y) {
            super(container, 0, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public ItemStack remove(int amount) {
            return player instanceof ServerPlayer ? takeCraft() : super.remove(amount);
        }
    }

    // ------------------------------------------------------------------ menu plumbing

    @Override
    public boolean stillValid(Player player) {
        return SelfInfusions.has(player, SelfInfusions.MORPHIC);
    }

    /** It stores nothing (the research text): everything goes back to the player. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        grid.removeChangedListener(onChange);
        if (!player.level().isClientSide()) {
            for (int i = 0; i < grid.getContainerSize(); i++) {
                ItemStack stack = grid.removeItemNoUpdate(i);
                if (!stack.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(stack);
                }
            }
        }
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        if (index == RESULT_SLOT) {
            if (!(player instanceof ServerPlayer)) {
                return ItemStack.EMPTY;
            }
            ItemStack crafted = takeCraft();
            if (crafted.isEmpty()) {
                return ItemStack.EMPTY;
            }
            player.getInventory().placeItemBackInInventory(crafted.copy());
            return crafted;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index >= PLAYER_START) {
            if (SlotWorkbenchWand.isUsableWand(stack) && !slots.get(WAND_SLOT).hasItem() && moveItemStackTo(stack, WAND_SLOT, WAND_SLOT + 1, false)) {
                // the wand went to its slot
            } else {
                for (int i = 0; i < MenuArcaneWorkbench.PRIMAL_ORDER.size() && !stack.isEmpty(); i++) {
                    if (SlotCrystalEssentia.isValidCrystal(stack, MenuArcaneWorkbench.PRIMAL_ORDER.get(i))) {
                        moveItemStackTo(stack, 10 + i, 11 + i, false);
                    }
                }
                if (!stack.isEmpty() && !moveItemStackTo(stack, CRAFT_START, CRAFT_START + 9, false)) {
                    return ItemStack.EMPTY;
                }
            }
        } else if (!moveItemStackTo(stack, PLAYER_START, PLAYER_END, true)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == copy.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return copy;
    }
}
