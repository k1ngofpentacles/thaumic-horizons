package dev.movingcastle.thaumichorizons.lens;

import dev.movingcastle.thaumichorizons.registry.THLens;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Lens Case menu (original {@code ContainerCase}): 6 x 3 slots at (37, 51) taking lenses one each, the player's inventory below.
 * Contents go back to the held case's component on every change and on close; the open case's inventory slot is locked.
 */
public final class LensCaseMenu extends AbstractContainerMenu {
    public static final int INVENTORY_Y = 151;
    public static final int HOTBAR_Y = 209;

    private final Player player;
    private final InteractionHand hand;
    private final SimpleContainer lenses;
    private final int lockedSlot;
    private boolean loading = true;

    public LensCaseMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, InteractionHand.values()[buf.readVarInt()]);
    }

    public LensCaseMenu(int id, Inventory inventory, InteractionHand hand) {
        super(THLens.CASE_MENU.get(), id);
        this.player = inventory.player;
        this.hand = hand;
        this.lenses = new SimpleContainer(LensCases.SLOTS) {
            @Override
            public void setChanged() {
                super.setChanged();
                LensCaseMenu.this.save();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        };
        NonNullList<ItemStack> stored = LensCases.read(this.player.getItemInHand(hand));
        for (int i = 0; i < LensCases.SLOTS; i++) {
            this.lenses.setItem(i, stored.get(i));
        }
        for (int i = 0; i < LensCases.SLOTS; i++) {
            this.addSlot(new Slot(this.lenses, i, 37 + 18 * (i % 6), 51 + 18 * (i / 6)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof LensItem;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, HOTBAR_Y));
        }
        this.lockedSlot = hand == InteractionHand.MAIN_HAND ? LensCases.SLOTS + 27 + inventory.selected : -1;
        this.loading = false;
    }

    public SimpleContainer lenses() {
        return this.lenses;
    }

    private void save() {
        if (this.loading || this.player.level().isClientSide()) {
            return;
        }
        ItemStack held = this.player.getItemInHand(this.hand);
        if (held.getItem() instanceof LensCaseItem) {
            NonNullList<ItemStack> out = NonNullList.withSize(LensCases.SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < LensCases.SLOTS; i++) {
                out.set(i, this.lenses.getItem(i));
            }
            LensCases.write(held, out);
        }
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId == this.lockedSlot && this.lockedSlot >= 0) {
            return;
        }
        if (clickType == ClickType.SWAP && this.hand == InteractionHand.MAIN_HAND && button == player.getInventory().selected) {
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index == this.lockedSlot) {
            return ItemStack.EMPTY;
        }
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        boolean moved;
        if (index < LensCases.SLOTS) {
            moved = this.moveItemStackTo(moving, LensCases.SLOTS, this.slots.size(), true);
        } else {
            moved = moving.getItem() instanceof LensItem && this.moveItemStackTo(moving, 0, LensCases.SLOTS, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.getItemInHand(this.hand).getItem() instanceof LensCaseItem;
    }

    @Override
    public void removed(Player player) {
        this.save();
        super.removed(player);
    }
}
