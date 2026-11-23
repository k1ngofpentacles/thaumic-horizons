package dev.movingcastle.thaumichorizons.soul;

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

/** The sieve's screen (original {@code ContainerSoulExtractor}): one soul sand slot at (64, 30), the player inventory at y 84 and 142. */
public final class SoulSieveMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    public SoulSieveMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(1));
        buf.readBlockPos();
    }

    public SoulSieveMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(THMenus.SOUL_SIEVE.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, 1);
        this.container = container;
        this.data = data;
        container.startOpen(inventory.player);
        this.addSlot(new Slot(container, 0, 64, 30) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.SOUL_SAND);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        this.addDataSlots(data);
    }

    public int ticksLeft() {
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
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, 37, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!stack.is(Items.SOUL_SAND) || !this.moveItemStackTo(stack, 0, 1, false)) {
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
}
