package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.NamedSign1122;

/** Single answers of 1.12.2's classes that mods build on. */
class SmallAnswers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theNameShowsOnlyUnderTheCrosshair() throws Exception {
        var dispatcher = Allocated.of(TileEntityRendererDispatcher.class);
        var renderer = new NamedSign1122.Renderer();
        renderer.setRendererDispatcher(dispatcher);
        var tile = new NamedSign1122.Tile();
        tile.setPos(new BlockPos(1, 64, 1));
        TileEntityRendererDispatcher.mcc$set$cameraHitResult(dispatcher, new RayTraceResult(new Vec3d(0, 0, 0), EnumFacing.UP, new BlockPos(2, 64, 1)));
        renderer.render(tile, 0, 0, 0, 0, -1, 1);
        assertTrue(renderer.log.isEmpty(), renderer.log.toString());
        TileEntityRendererDispatcher.mcc$set$cameraHitResult(dispatcher, new RayTraceResult(new Vec3d(0, 0, 0), EnumFacing.UP, new BlockPos(1, 64, 1)));
        renderer.render(tile, 0, 0, 0, 0, -1, 1);
        assertEquals(List.of("dark true", "Mine 12", "dark false"), renderer.log.stream().map(s -> s.replaceAll("\u00a7.", "")).toList());
    }

    @Test
    void theRenderDistanceWeightIsTheGames() {
        double before = Entity.getRenderDistanceWeight();
        try {
            Entity.setRenderDistanceWeight(2.5D);
            assertEquals(2.5D, Entity.getRenderDistanceWeight());
            assertEquals(2.5D, net.minecraft.world.entity.Entity.getViewScale());
        } finally {
            Entity.setRenderDistanceWeight(before);
        }
    }
}
