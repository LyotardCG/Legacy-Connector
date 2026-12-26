package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Smooth light beside a 1.13 block: its own value first, then dark only beside a full cube of a material that blocks movement. */
class BlockShade1132Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static float shade(Object block, BlockState state) {
        return Blocks1132.shade(block, state, EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    @Test
    void theModsAnswersDecide() {
        BlockState stone = Blocks.STONE.defaultBlockState();
        assertEquals(0.2F, shade(new Object(), stone));
        assertEquals(1.0F, shade((Blocks1132.FullCube) s -> false, stone), "a full shape, but no full cube by its own word");
        assertEquals(0.2F, shade((Blocks1132.FullCube) s -> true, stone));
        assertEquals(0.5F, shade((Blocks1132.LightValue) s -> 0.5F, stone));
        assertEquals(1.0F, shade((Blocks1132.FullCube) s -> true, Blocks.AIR.defaultBlockState()));
        assertEquals(1.0F, shade(new Object(), Blocks.OAK_STAIRS.defaultBlockState()));
    }
}
