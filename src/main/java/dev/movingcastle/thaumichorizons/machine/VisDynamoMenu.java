package dev.movingcastle.thaumichorizons.machine;

import dev.movingcastle.thaumichorizons.registry.THMachines;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Original {@code ContainerVisDynamo}: no slots; button ids 1-6 flip the six primal toggles (Aer, Terra, Ignis, Aqua, Ordo, Perditio). */
public final class VisDynamoMenu extends AbstractContainerMenu {
    private final ContainerData data;
    private final BlockPos pos;
    @Nullable
    private final VisDynamoBlockEntity be;

    public VisDynamoMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory, buf.readBlockPos(), new SimpleContainerData(6), null);
    }

    public VisDynamoMenu(int id, Inventory inventory, BlockPos pos, ContainerData data, @Nullable VisDynamoBlockEntity be) {
        super(THMachines.VIS_DYNAMO_MENU.get(), id);
        checkContainerDataCount(data, 6);
        this.data = data;
        this.pos = pos;
        this.be = be;
        this.addDataSlots(data);
    }

    public boolean enabled(int index) {
        return this.data.get(index) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 1 && id <= 6 && this.be != null) {
            this.be.toggle(id - 1);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.be != null && this.be.isRemoved()) {
            return false;
        }
        return player.distanceToSqr(this.pos.getX() + 0.5, this.pos.getY() + 0.5, this.pos.getZ() + 0.5) <= 64.0;
    }
}
