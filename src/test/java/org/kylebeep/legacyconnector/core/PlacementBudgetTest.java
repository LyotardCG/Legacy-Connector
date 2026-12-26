package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlacementBudgetTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private final Map<BlockPos, BlockState> world = new HashMap<>();
    /** Only what the budget uses of a level. */
    private final LevelAccessor level = (LevelAccessor) java.lang.reflect.Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (self, m, a) -> switch (m.getName()) {
        case "getBlockState" -> world.getOrDefault(a[0], Blocks.AIR.defaultBlockState());
        case "setBlock" -> world.put((BlockPos) a[0], (BlockState) a[1]) != a[1];
        case "getBlockEntity" -> null;
        default -> throw new UnsupportedOperationException(m.toString());
    });

    private boolean write(BlockPos pos, BlockState state) {
        if (PlacementBudget.refuses(level, pos)) return false;
        world.put(pos, state);
        return true;
    }

    @Test
    void refusesPastTheLimitAndPutsTheOldBlocksBack() {
        world.put(BlockPos.ZERO, Blocks.DIRT.defaultBlockState());
        var budget = PlacementBudget.begin(level, 3);
        int written = 0;
        for (int x = 0; x < 10; x++) if (write(new BlockPos(x, 0, 0), Blocks.STONE.defaultBlockState())) written++;
        assertEquals(3, written);
        assertTrue(write(BlockPos.ZERO, Blocks.GLASS.defaultBlockState())); // a position already counted may be written again
        assertEquals(7, budget.refused());
        assertEquals(3, budget.written());
        budget.restore();
        assertEquals(Blocks.DIRT.defaultBlockState(), world.get(BlockPos.ZERO));
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(new BlockPos(2, 0, 0)));
        assertFalse(PlacementBudget.refuses(level, new BlockPos(9, 0, 0)));
    }

    /** The game places a marker block, whose building then replaces the marker itself: the marker is not the old block. */
    @Test
    void aBlockThatBuildsOverItselfIsNotPutBack() {
        BlockPos at = new BlockPos(0, 1, 0);
        var budget = PlacementBudget.begin(level, 10);
        budget.remember(at);
        world.put(at, Blocks.SPONGE.defaultBlockState());
        assertFalse(budget.wroteBeside(at));
        assertTrue(write(at, Blocks.AIR.defaultBlockState()));
        assertFalse(budget.wroteBeside(at));
        assertTrue(write(at.above(), Blocks.STONE.defaultBlockState()));
        assertTrue(budget.wroteBeside(at));
        budget.restore();
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(at));
        assertEquals(Blocks.AIR.defaultBlockState(), world.get(at.above()));
    }

    @Test
    void countsOnlyItsOwnThread() throws InterruptedException {
        var budget = PlacementBudget.begin(level, 0);
        boolean[] refused = {true};
        Thread other = new Thread(() -> refused[0] = PlacementBudget.refuses(level, BlockPos.ZERO));
        other.start();
        other.join();
        assertFalse(refused[0]);
        assertTrue(PlacementBudget.refuses(level, BlockPos.ZERO));
        budget.restore();
    }
}
