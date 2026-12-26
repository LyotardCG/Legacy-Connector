package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelSimulatedRW;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A 1.14 tree written in code sets its blocks and collects its logs; its leaves then know their distance to the nearest log (else they decay). */
class TreeFeature1144Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        // the feature flags read the mod list while the blocks initialise; without one a failed Blocks class stays broken for every later test
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final class Pole extends TreeFeature1144<NoneFeatureConfiguration> {
        BoundingBox box;

        Pole() {
            super(d -> NoneFeatureConfiguration.INSTANCE, false);
        }

        @Override
        protected boolean doPlace(Set<BlockPos> logs, LevelSimulatedRW level, Random random, BlockPos pos, BoundingBox box) {
            this.box = box;
            setBlock(logs, level, pos, Blocks.OAK_LOG.defaultBlockState(), box);
            logs.add(pos); // tags are not bound in a unit test, so setBlock cannot tell a log
            for (int x = 1; x <= 8; x++) setBlock(logs, level, pos.east(x), Blocks.OAK_LEAVES.defaultBlockState(), box);
            return true;
        }
    }

    @Test
    void leavesGetTheirDistance() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        InvocationHandler world = (proxy, method, args) -> switch (method.getName()) {
            case "getBlockState" -> blocks.getOrDefault((BlockPos) args[0], Blocks.AIR.defaultBlockState());
            case "setBlock" -> {
                blocks.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                yield true;
            }
            default -> InvocationHandler.invokeDefault(proxy, method, args);
        };
        LevelAccessor level = (LevelAccessor) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {LevelAccessor.class}, world);
        Pole pole = new Pole();
        BlockPos at = new BlockPos(3, 64, 5);
        assertTrue(pole.place(level, null, new Random(1), at, NoneFeatureConfiguration.INSTANCE));
        for (int x = 1; x <= 6; x++) assertEquals(x, blocks.get(at.east(x)).getValue(LeavesBlock.DISTANCE));
        assertEquals(7, blocks.get(at.east(7)).getValue(LeavesBlock.DISTANCE));
        assertEquals(at.getX() + 8, pole.box.maxX());
    }
}
