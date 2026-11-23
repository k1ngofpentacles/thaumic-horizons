package dev.movingcastle.thaumichorizons.block;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.blood.SyringeAffinity;
import dev.movingcastle.thaumichorizons.registry.THBlocks;
import dev.movingcastle.thaumichorizons.registry.THItems;
import dev.movingcastle.thaumichorizons.registry.THTags;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.flow.EssentiaFlowHandler;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

/**
 * The Seroconverter's state (original {@code TileBloodInfuser}): slot 0 takes a blood syringe, slots 1-9 hold the finished
 * injections; up to eight units of essentia are selected; the machine pulls them one per tick from conduits on every face but the
 * top, then turns the syringe into an injection. It only ticks while a job is running ({@link #active}).
 * <ul>
 *   <li>{@code mode}: 0 off, 1 single (stops after one injection), 2 automatic;</li>
 *   <li>{@code selected}: aspect indices (see {@link SyringeAffinity#aspects()}), one entry per unit of essentia;</li>
 *   <li>{@code acquired}: aspect indices already drawn for the running job.</li>
 * </ul>
 */
public class SeroconverterBlockEntity extends BlockEntity implements WorldlyContainer, IEssentiaConduit {
    public static final int SLOTS = 10;
    public static final int MAX_SELECTED = 8;
    /** Menu data: [0] mode, [1..8] selected aspect index or -1, [9..16] 1 when that selected unit has been drawn. */
    public static final int DATA_SIZE = 17;
    private static final int SUCTION = 128;
    private static final int[] ALL_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final List<Integer> selected = new ArrayList<>();
    private final List<Integer> acquired = new ArrayList<>();
    private int mode;
    private boolean active;

    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == 0) {
                return SeroconverterBlockEntity.this.mode;
            }
            if (index <= MAX_SELECTED) {
                int i = index - 1;
                return i < SeroconverterBlockEntity.this.selected.size() ? SeroconverterBlockEntity.this.selected.get(i) : -1;
            }
            int i = index - 1 - MAX_SELECTED;
            return SeroconverterBlockEntity.this.isDrawn(i) ? 1 : 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_SIZE;
        }
    };

    public SeroconverterBlockEntity(BlockPos pos, BlockState state) {
        super(THBlocks.SEROCONVERTER_BLOCK_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- capabilities
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        EssentiaCapabilities.registerConduit(event, THBlocks.SEROCONVERTER_BLOCK_ENTITY.get(),
                (be, side) -> side != null && !be.connectsOn(side) ? null : be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, THBlocks.SEROCONVERTER_BLOCK_ENTITY.get(),
                (be, side) -> new SidedInvWrapper(be, side));
    }

    // ---------------------------------------------------------------- selection and mode (server side)
    public int mode() {
        return this.mode;
    }

    public void setMode(int mode) {
        this.mode = Math.max(0, Math.min(2, mode));
        this.changed();
    }

    public List<Integer> selected() {
        return this.selected;
    }

    /** Adds one unit of an aspect to the selection; false when the selection is full or the index is bad. */
    public boolean select(int aspectIndex) {
        if (this.selected.size() >= MAX_SELECTED || aspectIndex < 0 || aspectIndex >= SyringeAffinity.aspects().size()) {
            return false;
        }
        this.selected.add(aspectIndex);
        this.changed();
        return true;
    }

    /** Removes the unit at a position of the selection (later units move up). */
    public boolean deselect(int position) {
        if (position < 0 || position >= this.selected.size()) {
            return false;
        }
        this.selected.remove(position);
        // essentia already drawn for an aspect that is no longer selected enough times is lost (as the original)
        for (int a : new ArrayList<>(this.acquired)) {
            if (count(this.acquired, a) > count(this.selected, a)) {
                this.acquired.remove((Integer) a);
            }
        }
        this.changed();
        return true;
    }

    /** True when the selected unit at this position has been drawn already (original: the tag is greyed until it is). */
    public boolean isDrawn(int position) {
        if (position < 0 || position >= this.selected.size()) {
            return false;
        }
        int aspect = this.selected.get(position);
        int upTo = 0;
        for (int i = 0; i <= position; i++) {
            if (this.selected.get(i) == aspect) {
                upTo++;
            }
        }
        return count(this.acquired, aspect) >= upTo;
    }

    private static int count(List<Integer> list, int value) {
        int n = 0;
        for (int v : list) {
            if (v == value) {
                n++;
            }
        }
        return n;
    }

    /** The aspect index still to be drawn (first selected aspect not yet complete), or -1. */
    public int needed() {
        for (int a : this.selected) {
            if (count(this.acquired, a) < count(this.selected, a)) {
                return a;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------- job
    /** Recomputes whether the machine has work: running, a syringe in, a free output slot and a selection. */
    private void refreshActive() {
        this.active = this.mode > 0 && !this.items.get(0).isEmpty() && !this.selected.isEmpty() && this.freeOutput() >= 0;
    }

    private int freeOutput() {
        for (int i = 1; i < SLOTS; i++) {
            if (this.items.get(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    public boolean active() {
        return this.active;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SeroconverterBlockEntity be) {
        if (!be.active) {
            return;
        }
        int needed = be.needed();
        if (needed < 0) {
            be.finish();
            return;
        }
        be.draw(needed);
    }

    /** Pulls one unit of the needed aspect from the first neighbour conduit that offers it and is pulled less strongly than we pull. */
    private void draw(int aspectIndex) {
        Holder<IAspect> wanted = this.aspect(aspectIndex);
        if (wanted == null || this.level == null) {
            return;
        }
        for (Direction dir : Direction.values()) {
            if (dir == Direction.UP) {
                continue;
            }
            Direction touching = dir.getOpposite();
            IEssentiaConduit source = EssentiaFlowHandler.conduit(this.level, this.worldPosition.relative(dir), touching);
            if (source == null || !source.connectsOn(touching) || !source.releasesOn(touching)) {
                continue;
            }
            Holder<IAspect> offered = source.heldAspect(touching);
            if (offered == null || !offered.equals(wanted) || source.heldAmount(touching) < 1) {
                continue;
            }
            if (source.pull(touching).strength() < SUCTION && SUCTION >= source.pullThreshold() && source.extract(offered, 1, touching, false) == 1) {
                this.acquired.add(aspectIndex);
                this.changed();
                return;
            }
        }
    }

    /** Original completion: everything selected has been drawn, so the syringe becomes an injection in the first free output slot. */
    private void finish() {
        if (this.acquired.isEmpty()) {
            return;
        }
        int out = this.freeOutput();
        if (out < 0 || this.items.get(0).isEmpty()) {
            return;
        }
        ItemStack input = this.items.get(0);
        List<MobEffectInstance> effects = new ArrayList<>();
        for (SyringeAffinity.Result r : SyringeAffinity.compute(this.selected)) {
            MobEffectInstance instance = r.instance();
            if (instance != null) {
                effects.add(instance);
            }
        }
        List<Integer> colours = new ArrayList<>();
        for (int a : this.selected) {
            Holder<IAspect> aspect = this.aspect(a);
            if (aspect != null) {
                colours.add(aspect.value().color());
            }
        }
        ItemStack injection = new ItemStack(injectionFor(input));
        injection.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(SyringeAffinity.mixColour(colours)), effects));
        this.items.set(out, injection);
        input.shrink(1);
        if (input.isEmpty()) {
            this.items.set(0, ItemStack.EMPTY);
        }
        this.acquired.clear();
        if (this.mode == 1) {
            this.mode = 0;
        }
        this.changed();
    }

    /** The finished item for an input: the injection for a blood syringe; a blast phial (H5, by id) gives the registered blast phial. */
    private static Item injectionFor(ItemStack input) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(input.getItem());
        if (id.getPath().equals("blast_phial_blood")) {
            Optional<Item> phial = BuiltInRegistries.ITEM.getOptional(ThaumicHorizons.id("blast_phial"));
            if (phial.isPresent()) {
                return phial.get();
            }
        }
        return THItems.INJECTION.get();
    }

    @Nullable
    private Holder<IAspect> aspect(int index) {
        List<ResourceLocation> aspects = SyringeAffinity.aspects();
        if (index < 0 || index >= aspects.size() || this.level == null) {
            return null;
        }
        return Aspects.resolve(this.level, ResourceKey.create(IAspect.REGISTRY_KEY, aspects.get(index)));
    }

    /** One place for every state change: persist, recompute the job flag and the block's syringe model, sync. */
    private void changed() {
        this.refreshActive();
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            BlockState state = this.getBlockState();
            boolean blood = this.hasBlood();
            if (state.hasProperty(SeroconverterBlock.HAS_SYRINGE) && state.getValue(SeroconverterBlock.HAS_SYRINGE) != blood) {
                this.level.setBlock(this.worldPosition, state.setValue(SeroconverterBlock.HAS_SYRINGE, blood), Block.UPDATE_ALL);
            } else {
                this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_ALL);
            }
        }
    }

    /** Original {@code hasBlood()}: a syringe or any output present. */
    public boolean hasBlood() {
        return this.items.stream().anyMatch(s -> !s.isEmpty());
    }

    // ---------------------------------------------------------------- essentia (IEssentiaConduit)
    @Override
    public int insert(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        if (count < 1 || side == Direction.UP || !this.active) {
            return 0;
        }
        int needed = this.needed();
        Holder<IAspect> wanted = needed < 0 ? null : this.aspect(needed);
        if (wanted == null || !wanted.equals(type)) {
            return 0;
        }
        if (!simulate) {
            this.acquired.add(needed);
            this.changed();
        }
        return 1;
    }

    @Override
    public int roomFor(Holder<IAspect> type, Direction side) {
        return this.insert(type, 1, side, true);
    }

    @Override
    public int extract(Holder<IAspect> type, int count, Direction side, boolean simulate) {
        return 0;
    }

    @Nullable
    @Override
    public Holder<IAspect> heldAspect(@Nullable Direction side) {
        return null;
    }

    @Override
    public int heldAmount(@Nullable Direction side) {
        return 0;
    }

    @Override
    public EssentiaPull pull(@Nullable Direction side) {
        if (!this.active || side == Direction.UP) {
            return EssentiaPull.NONE;
        }
        int needed = this.needed();
        return needed < 0 ? EssentiaPull.NONE : EssentiaPull.of(this.aspect(needed), SUCTION);
    }

    @Override
    public int pullThreshold() {
        return 0;
    }

    @Override
    public boolean releasesOn(Direction side) {
        return false;
    }

    @Override
    public boolean receivesOn(Direction side) {
        return side != Direction.UP;
    }

    @Override
    public boolean connectsOn(Direction side) {
        return side != Direction.UP;
    }

    // ---------------------------------------------------------------- inventory
    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return this.items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack out = ContainerHelper.removeItem(this.items, slot, amount);
        if (!out.isEmpty()) {
            this.changed();
        }
        return out;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.changed();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && stack.is(THTags.SEROCONVERTER_INPUT);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot > 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return net.minecraft.world.Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.items.clear();
        this.changed();
    }

    // ---------------------------------------------------------------- saving
    private void saveIndices(CompoundTag tag, String key, List<Integer> indices) {
        ListTag list = new ListTag();
        List<ResourceLocation> aspects = SyringeAffinity.aspects();
        for (int i : indices) {
            if (i >= 0 && i < aspects.size()) {
                list.add(StringTag.valueOf(aspects.get(i).toString()));
            }
        }
        tag.put(key, list);
    }

    private static void loadIndices(CompoundTag tag, String key, List<Integer> out) {
        out.clear();
        List<ResourceLocation> aspects = SyringeAffinity.aspects();
        for (Tag t : tag.getList(key, Tag.TAG_STRING)) {
            int i = aspects.indexOf(ResourceLocation.parse(t.getAsString()));
            if (i >= 0) {
                out.add(i);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("mode", this.mode);
        this.saveIndices(tag, "Selected", this.selected);
        this.saveIndices(tag, "Acquired", this.acquired);
        ContainerHelper.saveAllItems(tag, this.items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.mode = tag.getInt("mode");
        loadIndices(tag, "Selected", this.selected);
        loadIndices(tag, "Acquired", this.acquired);
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
        this.refreshActive();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
