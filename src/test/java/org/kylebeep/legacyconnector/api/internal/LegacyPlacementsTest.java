package org.kylebeep.legacyconnector.api.internal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.api.LegacyBlocks;
import org.kylebeep.legacyconnector.api.LegacyVersion;

/** An addon's placement of a block applies to the version family it was registered for. */
class LegacyPlacementsTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static BlockState old(BlockState s) {
        return LegacyPlacements.placed(null, BlockPos.ZERO, s);
    }

    private static BlockState newer(BlockState s) {
        return LegacyPlacements.placed1122(null, BlockPos.ZERO, s);
    }

    @Test
    void eachFamilyHasItsOwn() {
        BlockState sponge = Blocks.SPONGE.defaultBlockState();
        BlockState clay = Blocks.CLAY.defaultBlockState();
        BlockState web = Blocks.COBWEB.defaultBlockState();
        assertTrue(LegacyBlocks.onLegacyPlace(Blocks.SPONGE, LegacyVersion.V1_7_10, (level, pos, state) -> null));
        assertNull(old(sponge));
        assertSame(sponge, newer(sponge));
        assertTrue(LegacyBlocks.onLegacyPlace(Blocks.CLAY, LegacyVersion.V1_8_9, (level, pos, state) -> web));
        assertTrue(LegacyPlacements.any1122());
        assertSame(web, newer(clay));
        assertSame(clay, old(clay));
        assertFalse(LegacyBlocks.onLegacyPlace(Blocks.COBWEB, LegacyVersion.V1_20_1, (level, pos, state) -> null));
        assertSame(web, old(web));
        assertSame(web, newer(web));
    }

    @Test
    void aPlacementThatThrowsPlacesTheBlock() {
        BlockState ice = Blocks.PACKED_ICE.defaultBlockState();
        LegacyBlocks.onLegacyPlace(Blocks.PACKED_ICE, LegacyVersion.V1_12_2, (level, pos, state) -> {
            throw new IllegalStateException("addon");
        });
        assertSame(ice, newer(ice));
    }
}
