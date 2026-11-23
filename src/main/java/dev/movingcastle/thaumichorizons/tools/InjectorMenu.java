package dev.movingcastle.thaumichorizons.tools;

import dev.movingcastle.thaumichorizons.registry.THTools;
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
 * The injector's drum (original {@code ContainerInjector}): seven ring slots that take an injection or a blast phial one at a time, and
 * the player's inventory. The chambers are written back to the held injector's {@code injector_ammo} component whenever they change
 * and on close, and only that component is touched (bug fix: the original replaced the whole NBT, deleting the enchantments). The held
 * injector's own inventory slot cannot be clicked.
 */
public final class InjectorMenu extends AbstractContainerMenu {
    /** Slot positions of the ring (original). */
    public static final int[][] RING = {{73, 10}, {99, 20}, {107, 47}, {92, 70}, {64, 72}, {45, 51}, {49, 24}};
    public static final int INVENTORY_Y = 108;
    public static final int HOTBAR_Y = 166;

    private final Player player;
    private final InteractionHand hand;
    private final SimpleContainer drum;
    private final int lockedSlot;
    private boolean loading = true;

    /** Client side: the hand comes from the open packet. */
    public InjectorMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, InteractionHand.values()[buf.readVarInt()]);
    }

    public InjectorMenu(int id, Inventory inventory, InteractionHand hand) {
        super(THTools.INJECTOR_MENU.get(), id);
        this.player = inventory.player;
        this.hand = hand;
        this.drum = new SimpleContainer(InjectorAmmo.SLOTS) {
            @Override
            public void setChanged() {
                super.setChanged();
                InjectorMenu.this.save();
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        };
        NonNullList<ItemStack> chambers = InjectorAmmo.read(this.player.getItemInHand(hand));
        for (int i = 0; i < InjectorAmmo.SLOTS; i++) {
            this.drum.setItem(i, chambers.get(i));
        }
        for (int i = 0; i < InjectorAmmo.SLOTS; i++) {
            this.addSlot(new Slot(this.drum, i, RING[i][0], RING[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return InjectorAmmo.isAmmo(stack);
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
        this.lockedSlot = hand == InteractionHand.MAIN_HAND ? InjectorAmmo.SLOTS + 27 + inventory.selected : -1;
        this.loading = false;
    }

    public SimpleContainer drum() {
        return this.drum;
    }

    /** Writes the chambers to the held injector (server only); nothing else on the stack changes. */
    private void save() {
        if (this.loading || this.player.level().isClientSide()) {
            return;
        }
        ItemStack held = this.player.getItemInHand(this.hand);
        if (held.getItem() instanceof InjectorItem) {
            NonNullList<ItemStack> chambers = NonNullList.withSize(InjectorAmmo.SLOTS, ItemStack.EMPTY);
            for (int i = 0; i < InjectorAmmo.SLOTS; i++) {
                chambers.set(i, this.drum.getItem(i));
            }
            InjectorAmmo.write(held, chambers);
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
        if (index < InjectorAmmo.SLOTS) {
            moved = this.moveItemStackTo(moving, InjectorAmmo.SLOTS, this.slots.size(), true);
        } else {
            moved = InjectorAmmo.isAmmo(moving) && this.moveItemStackTo(moving, 0, InjectorAmmo.SLOTS, false);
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
        return player.getItemInHand(this.hand).getItem() instanceof InjectorItem;
    }

    @Override
    public void removed(Player player) {
        this.save();
        super.removed(player);
    }
}
