package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LegacyRailShapesTest implements LegacyRailShapes.View {
    private final Map<BlockPos, BlockState> world = new HashMap<>();

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Override
    public BlockState get(BlockPos pos) {
        return world.get(pos);
    }

    @Override
    public void set(BlockPos pos, BlockState state) {
        world.put(pos.immutable(), state);
    }

    private void rail(int x, int y, int z) {
        set(new BlockPos(x, y, z), Blocks.RAIL.defaultBlockState());
        LegacyRailShapes.connect(this, new BlockPos(x, y, z));
    }

    private RailShape shape(int x, int y, int z) {
        return get(new BlockPos(x, y, z)).getValue(BlockStateProperties.RAIL_SHAPE);
    }

    @Test
    void aRowOfRailsWrittenWithOneMetadataFollowsItsOwnLine() {
        for (int x = 0; x < 9; x++) rail(x, 0, 0);
        for (int x = 0; x < 9; x++) assertEquals(RailShape.EAST_WEST, shape(x, 0, 0));
        for (int z = 0; z < 9; z++) rail(20, 0, z);
        for (int z = 0; z < 9; z++) assertEquals(RailShape.NORTH_SOUTH, shape(20, 0, z));
    }

    @Test
    void cornersAndSlopesConnect() {
        rail(0, 0, 0);
        rail(1, 0, 0);
        rail(1, 0, 1);
        assertEquals(RailShape.SOUTH_WEST, shape(1, 0, 0));
        assertEquals(RailShape.NORTH_SOUTH, shape(1, 0, 1));
        rail(10, 0, 0);
        rail(11, 1, 0);
        assertEquals(RailShape.ASCENDING_EAST, shape(10, 0, 0));
        assertEquals(RailShape.EAST_WEST, shape(11, 1, 0));
    }

    @Test
    void aPoweredRailNeverCurvesAndAFullTrackIsLeftAlone() {
        for (int x = 0; x < 3; x++) rail(x, 0, 0);
        rail(1, 0, 1);
        assertEquals(RailShape.EAST_WEST, shape(1, 0, 0));
        assertEquals(RailShape.NORTH_SOUTH, shape(1, 0, 1));
        rail(10, 0, 0);
        set(new BlockPos(11, 0, 0), Blocks.POWERED_RAIL.defaultBlockState());
        LegacyRailShapes.connect(this, new BlockPos(11, 0, 0));
        rail(11, 0, 1);
        assertEquals(RailShape.EAST_WEST, get(new BlockPos(11, 0, 0)).getValue(BlockStateProperties.RAIL_SHAPE_STRAIGHT));
    }
}
