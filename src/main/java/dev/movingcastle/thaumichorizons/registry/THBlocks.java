package dev.movingcastle.thaumichorizons.registry;

import dev.movingcastle.thaumichorizons.ThaumicHorizons;
import dev.movingcastle.thaumichorizons.block.SeroconverterBlock;
import dev.movingcastle.thaumichorizons.block.SeroconverterBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class THBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ThaumicHorizons.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ThaumicHorizons.MODID);

    // --- H1 cycle 2: Blood Alchemy. Original: iron, hardness 1, resistance 1, not opaque.
    public static final DeferredBlock<SeroconverterBlock> SEROCONVERTER = BLOCKS.register("seroconverter",
            () -> new SeroconverterBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.0F, 1.0F)
                    .sound(SoundType.METAL).noOcclusion()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeroconverterBlockEntity>> SEROCONVERTER_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("seroconverter", () -> BlockEntityType.Builder.of(SeroconverterBlockEntity::new, SEROCONVERTER.get()).build(null));

    // --- H1 cycle 5: the critter jar. Original: hardness 0.3, resistance 1, light 0.66 (10 of 15), glass, not opaque.
    public static final DeferredBlock<dev.movingcastle.thaumichorizons.jar.SoulJarBlock> SOUL_JAR = BLOCKS.register("soul_jar",
            () -> new dev.movingcastle.thaumichorizons.jar.SoulJarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.3F, 1.0F)
                    .sound(com.leclowndu93150.thaumaturge.registry.TTSoundTypes.JAR).lightLevel(state -> 10).noOcclusion()
                    .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumichorizons.jar.SoulJarBlockEntity>> SOUL_JAR_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("soul_jar", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumichorizons.jar.SoulJarBlockEntity::new, SOUL_JAR.get()).build(null));

    // --- H2: soul machines. Originals: sieve wood 0.7/1.0; inspiratron and soulforge glass 0.7/1.0; beacon iron 7/7, light 15.
    public static final DeferredBlock<dev.movingcastle.thaumichorizons.soul.SoulBlocks.Sieve> SOUL_SIEVE = BLOCKS.register("soul_sieve",
            () -> new dev.movingcastle.thaumichorizons.soul.SoulBlocks.Sieve(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.7F, 1.0F)
                    .sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<dev.movingcastle.thaumichorizons.soul.SoulBlocks.Inspiratron> INSPIRATRON = BLOCKS.register("inspiratron",
            () -> new dev.movingcastle.thaumichorizons.soul.SoulBlocks.Inspiratron(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.7F, 1.0F)
                    .sound(SoundType.GLASS).noOcclusion()));
    public static final DeferredBlock<dev.movingcastle.thaumichorizons.soul.SoulBlocks.Soulforge> SOULFORGE = BLOCKS.register("soulforge",
            () -> new dev.movingcastle.thaumichorizons.soul.SoulBlocks.Soulforge(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).strength(0.7F, 1.0F)
                    .sound(SoundType.GLASS).noOcclusion()));
    public static final DeferredBlock<dev.movingcastle.thaumichorizons.soul.SoulBlocks.Beacon> SOUL_BEACON = BLOCKS.register("soul_beacon",
            () -> new dev.movingcastle.thaumichorizons.soul.SoulBlocks.Beacon(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(7.0F, 7.0F)
                    .sound(SoundType.METAL).lightLevel(state -> 15).noOcclusion()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumichorizons.soul.SoulSieveBlockEntity>> SOUL_SIEVE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("soul_sieve", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumichorizons.soul.SoulSieveBlockEntity::new, SOUL_SIEVE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumichorizons.soul.InspiratronBlockEntity>> INSPIRATRON_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("inspiratron", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumichorizons.soul.InspiratronBlockEntity::new, INSPIRATRON.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumichorizons.soul.SoulforgeBlockEntity>> SOULFORGE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("soulforge", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumichorizons.soul.SoulforgeBlockEntity::new, SOULFORGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<dev.movingcastle.thaumichorizons.soul.SoulBeaconBlockEntity>> SOUL_BEACON_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("soul_beacon", () -> BlockEntityType.Builder.of(dev.movingcastle.thaumichorizons.soul.SoulBeaconBlockEntity::new, SOUL_BEACON.get()).build(null));

    private THBlocks() {
    }
}
