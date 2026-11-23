package dev.movingcastle.thaumichorizons.lens;

import com.leclowndu93150.thaumaturge.api.items.GogglesAccess;
import com.leclowndu93150.thaumaturge.registry.TTSounds;
import dev.movingcastle.thaumichorizons.registry.THLens;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import javax.annotation.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

/**
 * Lens storage and swapping (original {@code LensManager}). The worn lens is the component {@code thaumichorizons:lens} on the goggles
 * stack: the head slot, or a Curios slot (the same two places {@code GogglesAccess.wearsRevealingGear} reads). Lenses are found loose in
 * the 36 main inventory slots, in Lens Cases there, and in Lens Cases in any Curios slot (the belt); one lens of each kind.
 */
public final class LensManager {
    public static final String REMOVE = "remove";

    private LensManager() {
    }

    /** Where the goggles are: the stack and, for a Curios slot, the handler to commit changes through (so they sync). */
    public record Found(ItemStack stack, @Nullable IDynamicStackHandler handler, int slot) {
        public void commit() {
            if (this.handler != null) {
                this.handler.setStackInSlot(this.slot, this.stack);
            }
        }
    }

    /** Where a lens is: loose (caseIndex -1, holder is the lens stack) or in a case (holder is the case). */
    public record Source(LensType type, ItemStack holder, int caseIndex, @Nullable IDynamicStackHandler handler, int slot) {
    }

    @Nullable
    public static Found findGoggles(LivingEntity entity) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (GogglesAccess.isRevealing(head)) {
            return new Found(head, null, -1);
        }
        if (entity instanceof Player player) {
            for (ICurioStacksHandler h : curios(player)) {
                IDynamicStackHandler stacks = h.getStacks();
                for (int i = 0; i < stacks.getSlots(); i++) {
                    ItemStack stack = stacks.getStackInSlot(i);
                    if (GogglesAccess.isRevealing(stack)) {
                        return new Found(stack, stacks, i);
                    }
                }
            }
        }
        return null;
    }

    private static List<ICurioStacksHandler> curios(Player player) {
        return CuriosApi.getCuriosInventory(player).map(inv -> new ArrayList<>(inv.getCurios().values())).orElseGet(ArrayList::new);
    }

    @Nullable
    public static LensType lensOf(ItemStack goggles) {
        return LensType.byId(goggles.get(THLens.LENS.get()));
    }

    /** The lens the entity wears, or null. */
    @Nullable
    public static LensType current(LivingEntity entity) {
        Found found = findGoggles(entity);
        return found == null ? null : lensOf(found.stack());
    }

    public static void setLens(ItemStack goggles, @Nullable LensType type) {
        if (type == null) {
            goggles.remove(THLens.LENS.get());
        } else {
            goggles.set(THLens.LENS.get(), type.id);
        }
    }

    /** Every lens the player can reach, first of each kind (cases in Curios first, then the inventory). */
    public static Map<LensType, Source> collect(Player player) {
        Map<LensType, Source> out = new EnumMap<>(LensType.class);
        for (ICurioStacksHandler h : curios(player)) {
            IDynamicStackHandler stacks = h.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                addCase(out, stacks.getStackInSlot(i), stacks, i);
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.getItem() instanceof LensItem lens) {
                out.putIfAbsent(lens.type(), new Source(lens.type(), stack, -1, null, -1));
            } else {
                addCase(out, stack, null, -1);
            }
        }
        return out;
    }

    private static void addCase(Map<LensType, Source> out, ItemStack stack, @Nullable IDynamicStackHandler handler, int slot) {
        if (stack.getItem() instanceof LensCaseItem) {
            NonNullList<ItemStack> contents = LensCases.read(stack);
            for (int i = 0; i < contents.size(); i++) {
                if (contents.get(i).getItem() instanceof LensItem lens) {
                    out.putIfAbsent(lens.type(), new Source(lens.type(), stack, i, handler, slot));
                }
            }
        }
    }

    /** The lenses the wheel offers, in a fixed order. */
    public static List<LensType> available(Player player) {
        Map<LensType, Source> map = collect(player);
        List<LensType> out = new ArrayList<>();
        for (LensType type : LensType.values()) {
            if (map.containsKey(type)) {
                out.add(type);
            }
        }
        return out;
    }

    /** Server: swap to the named lens, or {@link #REMOVE}. Returns whether anything changed. */
    public static boolean change(Player player, String name) {
        Found goggles = findGoggles(player);
        if (goggles == null) {
            return false;
        }
        LensType worn = lensOf(goggles.stack());
        if (REMOVE.equals(name)) {
            if (worn == null || !stash(player, new ItemStack(worn.item()))) {
                return false;
            }
            setLens(goggles.stack(), null);
            goggles.commit();
            finish(player, 0.9F);
            return true;
        }
        LensType want = LensType.byId(name);
        if (want == null || want == worn) {
            return false;
        }
        Source source = collect(player).get(want);
        if (source == null) {
            return false;
        }
        ItemStack taken = take(source);
        if (worn != null && !stash(player, new ItemStack(worn.item()))) {
            giveBack(source, taken);
            return false;
        }
        setLens(goggles.stack(), want);
        goggles.commit();
        finish(player, 1.0F);
        return true;
    }

    private static void finish(Player player, float pitch) {
        player.level().playSound(null, player.blockPosition(), TTSounds.CAMERA_TICKS.get(), SoundSource.PLAYERS, 0.3F, pitch);
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
            LensEvents.refresh(sp);
        }
    }

    private static ItemStack take(Source source) {
        if (source.caseIndex() < 0) {
            return source.holder().split(1);
        }
        NonNullList<ItemStack> contents = LensCases.read(source.holder());
        ItemStack lens = contents.get(source.caseIndex()).copy();
        contents.set(source.caseIndex(), ItemStack.EMPTY);
        LensCases.write(source.holder(), contents);
        if (source.handler() != null) {
            source.handler().setStackInSlot(source.slot(), source.holder());
        }
        return lens;
    }

    private static void giveBack(Source source, ItemStack lens) {
        if (source.caseIndex() < 0) {
            source.holder().grow(1);
            return;
        }
        NonNullList<ItemStack> contents = LensCases.read(source.holder());
        contents.set(source.caseIndex(), lens);
        LensCases.write(source.holder(), contents);
        if (source.handler() != null) {
            source.handler().setStackInSlot(source.slot(), source.holder());
        }
    }

    /** Puts a lens in the first case with a free slot (Curios cases first), else the inventory. False if there is no room. */
    public static boolean stash(Player player, ItemStack lens) {
        for (ICurioStacksHandler h : curios(player)) {
            IDynamicStackHandler stacks = h.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                if (tryCase(stacks.getStackInSlot(i), lens)) {
                    stacks.setStackInSlot(i, stacks.getStackInSlot(i));
                    return true;
                }
            }
        }
        for (ItemStack stack : player.getInventory().items) {
            if (tryCase(stack, lens)) {
                return true;
            }
        }
        return player.getInventory().add(lens);
    }

    private static boolean tryCase(ItemStack stack, ItemStack lens) {
        if (!(stack.getItem() instanceof LensCaseItem)) {
            return false;
        }
        NonNullList<ItemStack> contents = LensCases.read(stack);
        for (int i = 0; i < contents.size(); i++) {
            if (contents.get(i).isEmpty()) {
                contents.set(i, lens.copy());
                LensCases.write(stack, contents);
                return true;
            }
        }
        return false;
    }
}
