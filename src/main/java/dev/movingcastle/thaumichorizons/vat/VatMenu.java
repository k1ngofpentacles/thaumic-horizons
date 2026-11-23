package dev.movingcastle.thaumichorizons.vat;

import dev.movingcastle.thaumichorizons.registry.THVat;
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
import org.jetbrains.annotations.Nullable;

/**
 * The vat's GUI (original {@code ContainerVat}, 176x209): sample slot at (63,32) and nutrient slot at (96,32), only with the
 * incarnation research; the player inventory at y 127 and 185. Data: occupant health and max health (tenths), mode, progress.
 */
public final class VatMenu extends AbstractContainerMenu {
    private final Container vat;
    private final ContainerData data;
    private final boolean incarnation;
    @Nullable
    private final VatBlockEntity be;

    public VatMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, null, new SimpleContainer(2), new SimpleContainerData(5), buf.readBlockPos() != null && buf.readBoolean());
    }

    public VatMenu(int id, Inventory inventory, VatBlockEntity be, boolean incarnation) {
        this(id, inventory, be, be.inventory(), be.menuData(), incarnation);
    }

    private VatMenu(int id, Inventory inventory, @Nullable VatBlockEntity be, Container vat, ContainerData data, boolean incarnation) {
        super(THVat.MENU.get(), id);
        this.be = be;
        this.vat = vat;
        this.data = data;
        this.incarnation = incarnation;
        addDataSlots(data);
        if (incarnation) {
            addSlot(new Slot(vat, 0, 63, 32) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return VatBlockEntity.isSample(stack);
                }
            });
            addSlot(new Slot(vat, 1, 96, 32) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return VatBlockEntity.isNutrients(stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 127 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 185));
        }
    }

    public boolean hasIncarnation() {
        return incarnation;
    }

    /** Occupant health in HP, or -1 with none. */
    public float health() {
        return data.get(0) < 0 ? -1.0F : data.get(0) / 10.0F;
    }

    public float maxHealth() {
        return data.get(1) < 0 ? -1.0F : data.get(1) / 10.0F;
    }

    public int mode() {
        return data.get(2);
    }

    public int progress() {
        return data.get(3);
    }

    /** Bit {@code i} set when the occupant carries infusion number {@code i + 1} (icon strip). */
    public int traitMask() {
        return data.get(4);
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || (!be.isRemoved() && player.distanceToSqr(be.getBlockPos().getX() + 0.5, be.getBlockPos().getY() - 1.0,
                be.getBlockPos().getZ() + 0.5) <= 64.0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        int own = incarnation ? 2 : 0;
        boolean moved;
        if (index < own) {
            moved = moveItemStackTo(moving, own, slots.size(), true);
        } else if (incarnation && VatBlockEntity.isNutrients(moving)) {
            moved = moveItemStackTo(moving, 1, 2, false);
        } else if (incarnation && VatBlockEntity.isSample(moving)) {
            moved = moveItemStackTo(moving, 0, 1, false);
        } else {
            moved = false;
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
}
