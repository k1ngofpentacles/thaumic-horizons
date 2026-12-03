package dev.movingcastle.thaumichorizons.planar.plane;

import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import dev.movingcastle.thaumichorizons.planar.RiftBlockEntity;
import dev.movingcastle.thaumichorizons.planar.VoidCraft;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * The void-craft handler of the primordial pearl (original {@code TileVortex.handlePocketPlaneStuff}): a pearl dropped into a stable rift is used
 * up whole (decision 5a: the host pearl has eight uses, the original used the item up) and makes a plane from the rift's aspects. The rift then
 * can no longer void-craft nor make a second plane. Generation is lazy: only the record is made here, chunks draw themselves when first loaded.
 */
public final class PlaneCreation implements VoidCraft.Handler {
    public static final PlaneCreation INSTANCE = new PlaneCreation();

    private PlaneCreation() {
    }

    @Override
    public boolean claims(ItemStack stack) {
        return PlaneConfig.enabled() && stack.is(TTItems.PRIMORDIAL_PEARL.get());
    }

    @Override
    public void handle(ServerLevel level, RiftBlockEntity rift, ItemEntity item) {
        if (rift.createdDimension() || level.dimension().equals(RiftBlockEntity.POCKET) || level.getServer().getLevel(RiftBlockEntity.POCKET) == null) {
            return;
        }
        PlaneData data = PlaneData.get(level.getServer());
        PlaneRecord rec = build(data.nextId(), nameOf(item), level.random.nextLong(), hostAmounts(rift), colourPairs(rift), PlaneConfig.radiusScale(),
                level.dimension().location().toString(), rift.getBlockPos());
        data.put(rec);
        PlaneRepair.planeCreated(level.getServer().getLevel(RiftBlockEntity.POCKET), rec);
        rift.setPlaneId(rec.id());
        rift.setCreatedDimension(true);
        item.discard();
        BlockPos pos = rift.getBlockPos();
        level.sendParticles(ParticleTypes.EXPLOSION, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, pos, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0F, 0.7F);
        PlaneNames.sendAll(level.getServer());
    }

    /** The plane name: the pearl's anvil name, else the thrower's (or owner's) name with the original's suffix. */
    static String nameOf(ItemEntity item) {
        ItemStack stack = item.getItem();
        if (stack.has(DataComponents.CUSTOM_NAME)) {
            return stack.getHoverName().getString();
        }
        Entity owner = item.getOwner();
        return owner != null ? owner.getName().getString() + "'s Pocket Plane" : "Pocket Plane";
    }

    public static Map<String, Integer> hostAmounts(RiftBlockEntity rift) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (AspectInstance e : rift.aspects().entries()) {
            e.aspect().unwrapKey().ifPresent(k -> out.merge(k.location().getPath(), e.amount(), Integer::sum));
        }
        return out;
    }

    static List<int[]> colourPairs(RiftBlockEntity rift) {
        List<int[]> out = new ArrayList<>();
        for (AspectInstance e : rift.aspects().entries()) {
            out.add(new int[] {e.aspect().value().color(), e.amount()});
        }
        return out;
    }

    /** The record of a new plane: the whole recipe of the original's {@code generatePocketPlane} that is data (radius, colour, effects, profile). Pure. */
    public static PlaneRecord build(int id, String name, long seed, Map<String, Integer> host, List<int[]> colours, double scale, String returnDim,
            BlockPos returnPos) {
        PlaneProfile profile = AspectTerms.profile(host);
        int radius = PlaneMath.radius(profile.total(), scale);
        int colour = PlaneMath.colour(colours, profile.total());
        return new PlaneRecord(id, name, colour, radius, seed, profile, PlaneMath.effects(profile), returnDim, returnPos, List.of());
    }
}
