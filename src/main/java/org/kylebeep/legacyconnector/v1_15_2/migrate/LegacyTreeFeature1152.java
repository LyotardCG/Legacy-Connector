package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelSimulatedRW;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.LevelWriter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.kylebeep.legacyconnector.v1_16_5.world.Features1165;
import org.kylebeep.legacyconnector.v1_16_5.world.Trees1165;

/**
 * 1.14/1.15's {@code AbstractTreeFeature}: a mod's tree writes its blocks in {@code doPlace} and records them in the logs and leaves sets; the decorators,
 * the leaves' distances and the shape update after it are the 1.16.5 stage's ({@link Trees1165#placeLegacy}). The helpers are 1.15's.
 */
public abstract class LegacyTreeFeature1152<T extends TreeConfiguration> extends Feature<T> {
    private static final java.lang.invoke.MethodHandle DO_PLACE = java.util.Objects.requireNonNull(org.kylebeep.legacyconnector.util.OwnMethods.own(
            LegacyTreeFeature1152.class, "doPlace", LevelSimulatedRW.class, Random.class, BlockPos.class, Set.class, Set.class, BoundingBox.class,
            TreeConfiguration.class));

    @SuppressWarnings("unchecked")
    public LegacyTreeFeature1152(Function<?, ?> deserializer) {
        super((com.mojang.serialization.Codec<T>) Worldgen1152.codec(deserializer));
    }

    protected abstract boolean doPlace(LevelSimulatedRW level, Random random, BlockPos pos, Set<BlockPos> logs, Set<BlockPos> leaves, BoundingBox box, T config);

    @Override
    public boolean place(FeaturePlaceContext<T> context) {
        return Trees1165.placeLegacy(this, DO_PLACE, context);
    }

    protected static boolean isFree(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> s.isAir() || s.is(BlockTags.LEAVES) || s.is(Blocks.GRASS_BLOCK) || Features1165.isDirt(s.getBlock())
                || s.is(BlockTags.LOGS) || s.is(BlockTags.SAPLINGS) || s.is(Blocks.VINE));
    }

    public static boolean isAir(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, BlockState::isAir);
    }

    protected static boolean isDirt(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> Features1165.isDirt(s.getBlock()) && !s.is(Blocks.GRASS_BLOCK) && !s.is(Blocks.MYCELIUM));
    }

    protected static boolean isVine(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> s.is(Blocks.VINE));
    }

    public static boolean isBlockWater(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> s.is(Blocks.WATER));
    }

    public static boolean isAirOrLeaves(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> s.isAir() || s.is(BlockTags.LEAVES));
    }

    public static boolean isGrassOrDirt(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> Features1165.isDirt(s.getBlock()));
    }

    protected static boolean isGrassOrDirtOrFarmland(LevelSimulatedReader level, BlockPos pos) {
        return Features1165.isGrassOrDirtOrFarmland(level, pos);
    }

    public static boolean isReplaceablePlant(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, s -> s.canBeReplaced() && !s.isAir() && s.getFluidState().isEmpty());
    }

    /** Forge's soil questions with the sapling the tree grows from: dirt-like ground (and farmland). */
    protected static boolean isSoil(LevelSimulatedReader level, BlockPos pos, legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable sapling) {
        return isGrassOrDirt(level, pos);
    }

    protected static boolean isSoilOrFarm(LevelSimulatedReader level, BlockPos pos, legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable sapling) {
        return isGrassOrDirtOrFarmland(level, pos);
    }

    protected void setDirtAt(LevelSimulatedRW level, BlockPos pos) {
        if (!isDirt(level, pos)) setBlock(level, pos, Blocks.DIRT.defaultBlockState());
    }

    /** Forge's {@code setDirtAt(level, pos, origin)}. */
    protected void setDirtAt(LevelSimulatedRW level, BlockPos pos, BlockPos origin) {
        setDirtAt(level, pos);
    }

    protected boolean placeLog(LevelSimulatedRW level, Random random, BlockPos pos, Set<BlockPos> logs, BoundingBox box, TreeConfiguration config) {
        if (!isAirOrLeaves(level, pos) && !isReplaceablePlant(level, pos) && !isBlockWater(level, pos)) return false;
        setBlock(level, pos, config.trunkProvider.getState(org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182.source(random), pos), box);
        logs.add(pos.immutable());
        return true;
    }

    protected boolean placeLeaf(LevelSimulatedRW level, Random random, BlockPos pos, Set<BlockPos> leaves, BoundingBox box, TreeConfiguration config) {
        if (!isAirOrLeaves(level, pos) && !isReplaceablePlant(level, pos) && !isBlockWater(level, pos)) return false;
        setBlock(level, pos, config.foliageProvider.getState(org.kylebeep.legacyconnector.v1_18_2.migrate.Random1182.source(random), pos), box);
        leaves.add(pos.immutable());
        return true;
    }

    @Override
    protected void setBlock(LevelWriter level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 19);
    }

    protected final void setBlock(LevelWriter level, BlockPos pos, BlockState state, BoundingBox box) {
        Trees1165.setBlock(level, pos, state, box);
    }
}
