package dev.movingcastle.thaumichorizons.soul;

import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THMenus;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The Inspiratron's screen (original {@code ContainerInspiratron}): paper at (15, 42), take-only fragments at (146, 42), inventory at y 137 and 195. */
public final class InspiratronMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public InspiratronMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(2), new SimpleContainerData(1));
        buf.readBlockPos();
    }

    public InspiratronMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(THMenus.INSPIRATRON.get(), id);
        checkContainerSize(container, 2);
        checkContainerDataCount(data, 1);
        this.container = container;
        this.data = data;
        container.startOpen(inventory.player);
        this.addSlot(new Slot(container, 0, 15, 42) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.PAPER);
            }
        });
        this.addSlot(new Slot(container, 1, 146, 42) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 137 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 195));
        }
        this.addDataSlots(data);
    }

    public int progress() {
        return this.data.get(0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!this.moveItemStackTo(stack, 2, 38, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!stack.is(Items.PAPER) || !this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    /** Referenced so the fragment item is loaded with the menu (output slot content type). */
    static boolean isFragment(ItemStack stack) {
        return stack.is(THItems.KNOWLEDGE_FRAGMENT.get());
    }
}
