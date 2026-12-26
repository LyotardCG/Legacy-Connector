package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.pathfinder.PathType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.migrate.Pathing1165;

/** A mod's own {@code TreeFeature.doPlace} of 1.18.2 and 1.19.2, and the old body of {@code evaluateBlockPathType}. */
class OwnTrees1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static class Tree1182 extends TreeFeature {
        Tree1182() {
            super(TreeConfiguration.CODEC);
        }

        public final boolean doPlace(WorldGenLevel level, Random random, BlockPos pos, BiConsumer<BlockPos, BlockState> logs,
                BiConsumer<BlockPos, BlockState> leaves, TreeConfiguration config) {
            logs.accept(pos, Blocks.OAK_LOG.defaultBlockState());
            leaves.accept(pos.above(), Blocks.OAK_LEAVES.defaultBlockState());
            return random != null;
        }
    }

    private static class Tree1192 extends TreeFeature {
        Tree1192() {
            super(TreeConfiguration.CODEC);
        }

        public boolean doPlace(WorldGenLevel level, RandomSource random, BlockPos pos, BiConsumer<BlockPos, BlockState> roots,
                BiConsumer<BlockPos, BlockState> logs, BiConsumer<BlockPos, BlockState> leaves, TreeConfiguration config) {
            if (pos.getY() < 0) throw new IllegalStateException("below the world");
            roots.accept(pos.below(), Blocks.DIRT.defaultBlockState());
            logs.accept(pos, Blocks.OAK_LOG.defaultBlockState());
            leaves.accept(pos.above(), Blocks.OAK_LEAVES.defaultBlockState());
            return pos.getY() < 100;
        }
    }

    private static boolean grow(TreeFeature tree, BlockPos pos, List<String> done) {
        return OwnTrees1192.place(OwnTrees1192.of(tree.getClass()), tree, null, RandomSource.create(1), pos, (p, s) -> done.add("root " + p.getY()),
                (p, s) -> done.add("log " + p.getY()), (p, s) -> done.add("leaf " + p.getY()), null);
    }

    @Test
    void aModsOwnTreeIsGrownThroughTheGamesSetters() {
        List<String> done = new ArrayList<>();
        assertTrue(grow(new Tree1182() {}, new BlockPos(0, 64, 0), done), "found in a superclass");
        assertEquals(List.of("log 64", "leaf 65"), done);
        done.clear();
        assertTrue(grow(new Tree1192(), new BlockPos(0, 64, 0), done));
        assertEquals(List.of("root 63", "log 64", "leaf 65"), done);
        assertFalse(grow(new Tree1192(), new BlockPos(0, 100, 0), done), "its answer comes back");
        assertFalse(grow(new Tree1192(), new BlockPos(0, -1, 0), done), "world generation never throws");
        assertNull(OwnTrees1192.of(TreeFeature.class));
    }

    @Test
    void theOldBlockTypeRules() {
        assertEquals(PathType.WALKABLE_DOOR, evaluate(true, true, PathType.DOOR_WOOD_CLOSED));
        assertEquals(PathType.DOOR_WOOD_CLOSED, evaluate(true, false, PathType.DOOR_WOOD_CLOSED));
        assertEquals(PathType.BLOCKED, evaluate(true, false, PathType.DOOR_OPEN));
        assertEquals(PathType.DOOR_OPEN, evaluate(false, true, PathType.DOOR_OPEN));
        assertEquals(PathType.UNPASSABLE_RAIL, evaluate(true, true, PathType.RAIL));
        assertEquals(PathType.BLOCKED, evaluate(true, true, PathType.LEAVES));
        assertEquals(PathType.WALKABLE, evaluate(false, false, PathType.WALKABLE));
    }

    private static PathType evaluate(boolean open, boolean enter, PathType type) {
        return Pathing1165.evaluateBlockPathType(null, EmptyBlockGetter.INSTANCE, open, enter, BlockPos.ZERO, type);
    }
}
