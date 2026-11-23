package dev.movingcastle.thaumichorizons.menu;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.research.pool.AspectPoolAccess;
import dev.movingcastle.thaumichorizons.block.SeroconverterBlockEntity;
import dev.movingcastle.thaumichorizons.blood.SyringeAffinity;
import dev.movingcastle.thaumichorizons.registry.THMenus;
import dev.movingcastle.thaumichorizons.registry.THTags;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * The Seroconverter's screen (original {@code ContainerBloodInfuser}): the syringe slot, nine take-only outputs and the player's
 * inventory. The selection and mode live on the block entity and reach the client through {@link ContainerData}; button clicks
 * ({@link #clickMenuButton}) change them: {@code 0-2} set the mode (off, single, automatic), {@code 3 + position} removes a
 * selected unit, {@code ADD + aspect index} adds one (the server checks that the player has discovered the aspect).
 */
public final class SeroconverterMenu extends AbstractContainerMenu {
    public static final int BUTTON_REMOVE = 3;
    public static final int BUTTON_ADD = 100;
    private final Container container;
    private final ContainerData data;
    @Nullable
    private final SeroconverterBlockEntity be;

    public SeroconverterMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        // client side: a plain container and plain data, filled by the server's slot and data packets
        this(id, inventory, new SimpleContainer(SeroconverterBlockEntity.SLOTS), new SimpleContainerData(SeroconverterBlockEntity.DATA_SIZE), null);
        buf.readBlockPos();
    }

    public SeroconverterMenu(int id, Inventory inventory, Container container, ContainerData data, @Nullable SeroconverterBlockEntity be) {
        super(THMenus.SEROCONVERTER.get(), id);
        checkContainerSize(container, SeroconverterBlockEntity.SLOTS);
        checkContainerDataCount(data, SeroconverterBlockEntity.DATA_SIZE);
        this.container = container;
        this.data = data;
        this.be = be;
        container.startOpen(inventory.player);
        this.addSlot(new Slot(container, 0, 16, 37) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(THTags.SEROCONVERTER_INPUT);
            }
        });
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 3; row++) {
                this.addSlot(new Slot(container, 1 + col * 3 + row, 108 + col * 18, 19 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return false;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 137 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, 195));
        }
        this.addDataSlots(this.data);
    }

    // ---------------------------------------------------------------- state the screen reads
    public int mode() {
        return this.data.get(0);
    }

    /** Aspect index (see {@link SyringeAffinity#aspects()}) at a selection position, or -1. */
    public int selectedAt(int position) {
        return this.data.get(1 + position);
    }

    public boolean drawnAt(int position) {
        return this.data.get(1 + SeroconverterBlockEntity.MAX_SELECTED + position) != 0;
    }

    public int selectedCount() {
        int n = 0;
        while (n < SeroconverterBlockEntity.MAX_SELECTED && this.selectedAt(n) >= 0) {
            n++;
        }
        return n;
    }

    // ---------------------------------------------------------------- server side
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (this.be == null) {
            return false;
        }
        if (id >= 0 && id <= 2) {
            this.be.setMode(id);
            return true;
        }
        if (id >= BUTTON_REMOVE && id < BUTTON_REMOVE + SeroconverterBlockEntity.MAX_SELECTED) {
            return this.be.deselect(id - BUTTON_REMOVE);
        }
        if (id >= BUTTON_ADD && id < BUTTON_ADD + SyringeAffinity.aspects().size()) {
            int index = id - BUTTON_ADD;
            Holder<IAspect> aspect = Aspects.resolve(player.level(), ResourceKey.create(IAspect.REGISTRY_KEY, SyringeAffinity.aspects().get(index)));
            // the original trusted the index in the player's own known-aspect list; here the server checks the discovery
            if (aspect == null || !SyringeAffinity.hasEffects(index) || !AspectPoolAccess.isDiscovered(player, aspect)) {
                return false;
            }
            return this.be.select(index);
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        boolean moved;
        if (index < SeroconverterBlockEntity.SLOTS) {
            moved = this.moveItemStackTo(moving, SeroconverterBlockEntity.SLOTS, this.slots.size(), true);
        } else {
            moved = moving.is(THTags.SEROCONVERTER_INPUT) && this.moveItemStackTo(moving, 0, 1, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (moving.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, moving);
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }
}
