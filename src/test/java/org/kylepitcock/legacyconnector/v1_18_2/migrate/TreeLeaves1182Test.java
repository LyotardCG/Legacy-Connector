package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.18.2's {@code TreeFeature.updateLeaves(level, box, logs, decorations)} on 1.21.1's (level, box, logs, decorations, roots): the leaf distances count
 * from the logs, so a 1.18.2 tree's leaves keep the distance that stops them decaying.
 */
class TreeLeaves1182Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void leavesNextToTheLogsGetDistanceOne() {
        BlockPos log = new BlockPos(2, 0, 2);
        BlockPos leaf = new BlockPos(2, 1, 2);
        BlockPos far = new BlockPos(2, 2, 2);
        Map<BlockPos, BlockState> world = new HashMap<>();
        world.put(log, Blocks.OAK_LOG.defaultBlockState());
        world.put(leaf, Blocks.OAK_LEAVES.defaultBlockState());
        world.put(far, Blocks.OAK_LEAVES.defaultBlockState());
        Map<BlockPos, BlockState> written = new HashMap<>();
        LevelAccessor level = (LevelAccessor) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "getBlockState":
                    return world.getOrDefault((BlockPos) args[0], Blocks.AIR.defaultBlockState());
                case "setBlock":
                    written.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                    world.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                    return true;
                default:
                    Class<?> r = method.getReturnType();
                    if (r == boolean.class) return false;
                    if (r == int.class) return 0;
                    if (r == long.class) return 0L;
                    return null;
            }
        });
        Members1182.updateLeaves(level, new BoundingBox(0, 0, 0, 4, 4, 4), Set.of(log), Set.of());
        assertEquals(1, written.get(leaf).getValue(BlockStateProperties.DISTANCE), "the leaf touching the log");
        assertEquals(2, written.get(far).getValue(BlockStateProperties.DISTANCE), "one leaf further");
    }
}
