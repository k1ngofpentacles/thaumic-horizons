package dev.movingcastle.thaumichorizons.planar.cloud;

import com.leclowndu93150.thaumaturge.api.damagesource.TTDamageTypes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the ten planar clouds (original {@code BlockCloud} metadata 0-9; here one block per kind): unbreakable, no collision, not opaque, light 15 for the
 * glowing kinds. It has no block entity and does not tick: the {@link CloudControllers} keep the clouds of each loaded chunk and act while the overworld
 * rains. Plasma and Alloy set what stands in them on fire for 6 seconds, Acid dissolves it for 1 damage a tick (original {@code onEntityCollidedWithBlock}).
 */
public final class CloudBlock extends Block {
    public static final MapCodec<CloudBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("kind").forGetter(b -> b.kind.blockName()), propertiesCodec())
            .apply(i, (name, props) -> new CloudBlock(CloudKind.byBlockName(name), props)));

    private final CloudKind kind;

    public CloudBlock(CloudKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public CloudKind kind() {
        return this.kind;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    /** Hides its faces against the same kind (original {@code shouldSideBeRendered}). */
    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
        return adjacent.is(this) || super.skipRendering(state, adjacent, direction);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide()) {
            return;
        }
        if (this.kind.setsOnFire()) {
            entity.igniteForSeconds(6.0F);
        } else if (this.kind == CloudKind.ACID) {
            entity.hurt(level.damageSources().source(TTDamageTypes.DISSOLVE), 1.0F);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel server && !oldState.is(this)) {
            CloudControllers.add(server, pos, this.kind);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel server && !newState.is(this)) {
            CloudControllers.remove(server, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
