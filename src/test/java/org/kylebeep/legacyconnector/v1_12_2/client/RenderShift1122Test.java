package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.VboRenderList;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.ViewFrustum;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.CompiledChunk;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.ListedRenderChunk;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.RenderChunk;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import org.junit.jupiter.api.Test;

/**
 * 1.12 chunk rendering as mods drive it. The world-last floor shift: a shifted generator alone never moves a mod's drawing (Embers'
 * particles sank 64 blocks). Mods that search the chunks around a camera of their own (SecurityCraft's frame feed) build render chunks
 * outside the game's grid, search entries and chunk containers.
 */
class RenderShift1122Test {
    @Test
    void modWithShiftedGeneratorDrawsAtWorldHeight() {
        assertFalse(RenderShift1122.shiftsWorldLast("embers", true));
        assertFalse(RenderShift1122.shiftsWorldLast("mist", true));
    }

    @Test
    void modWithoutShiftedGeneratorIsNeverMoved() {
        assertFalse(RenderShift1122.shiftsWorldLast("embers", false));
        assertFalse(RenderShift1122.shiftsWorldLast(null, true));
    }

    @Test
    void onlyTheModACompatibilityPatchNamesIsMovedAndOnlyWithAShiftedGenerator() {
        var before = RenderShift1122.generationSpaceDrawing;
        try {
            RenderShift1122.generationSpaceDrawing =
                    org.kylebeep.legacyconnector.compat.mods.customoregen.ConfiguredVeins::madeBy;
            assertTrue(RenderShift1122.shiftsWorldLast("customoregen", true));
            assertFalse(RenderShift1122.shiftsWorldLast("customoregen", false), "split generation: its positions are world positions");
            assertFalse(RenderShift1122.shiftsWorldLast("embers", true));
        } finally {
            RenderShift1122.generationSpaceDrawing = before;
        }
    }

    @Test
    void aModsOwnRenderChunkKeepsItsPositionBoxAndCompiledState() {
        RenderChunk chunk = new ListedRenderChunk(null, null, 0);
        chunk.setPosition(16, 64, -32);
        assertEquals(16, chunk.getPosition().getX());
        assertEquals(-32, chunk.getPosition().getZ());
        AxisAlignedBB box = RenderChunk.mcc$get$boundingBox(chunk);
        assertEquals(16.0, box.minX);
        assertEquals(80.0, box.maxY);
        assertEquals(-16.0, box.maxZ);
        assertNull(RenderChunk.mcc$get$compileTask(chunk), "no 1.12 compile is in flight");
        assertEquals(-1, ((ListedRenderChunk) chunk).getDisplayList(BlockRenderLayer.SOLID, CompiledChunk.DUMMY));
        assertTrue(chunk.needsUpdate(), "a new chunk waits for its first compile");
        chunk.clearNeedsUpdate();
        assertFalse(chunk.needsUpdate());
        chunk.setNeedsUpdate(false);
        assertTrue(chunk.needsUpdate());
        assertFalse(chunk.needsImmediateUpdate());
        chunk.setNeedsUpdate(true);
        assertTrue(chunk.needsImmediateUpdate());
        chunk.clearNeedsUpdate();
        assertFalse(chunk.needsImmediateUpdate());
        assertNull(chunk.mcc$ownIfAny(), "nothing is compiled for a chunk no view has drawn");

        CompiledChunk compiled = new CompiledChunk();
        chunk.setCompiledChunk(compiled);
        assertSame(compiled, chunk.getCompiledChunk());
        chunk.deleteGlResources();
        assertSame(CompiledChunk.DUMMY, chunk.getCompiledChunk(), "freed chunks lose what was compiled into them");
    }

    @Test
    void searchEntriesKeepTheirChunkAndCrossedSides() {
        RenderGlobal global = new RenderGlobal(null);
        RenderChunk chunk = new RenderChunk(null, global, 3);
        RenderGlobal.ContainerLocalRenderInformation info = global.new ContainerLocalRenderInformation(chunk, EnumFacing.NORTH, 2);
        assertSame(chunk, info.renderChunk);
        assertSame(EnumFacing.NORTH, info.facing);
        assertEquals(2, info.counter);
        assertFalse(info.hasDirection(EnumFacing.UP));
        info.setDirection((byte) 0, EnumFacing.UP);
        assertTrue(info.hasDirection(EnumFacing.UP));
        assertFalse(info.hasDirection(EnumFacing.DOWN));
    }

    static final class Queue extends VboRenderList {
        int size() {
            return renderChunks.size();
        }
    }

    @Test
    void theGamesChunkContainerCollectsAndEmptiesPerLayer() {
        assertTrue(new RenderGlobal(null).renderContainer instanceof VboRenderList);
        Queue queue = new Queue();
        queue.initialize(1.0, 2.0, 3.0);
        queue.addRenderChunk(new RenderChunk(null, null, 0), BlockRenderLayer.SOLID);
        queue.addRenderChunk(new RenderChunk(null, null, 1), BlockRenderLayer.SOLID);
        assertEquals(2, queue.size());
        queue.renderChunkLayer(BlockRenderLayer.SOLID);
        assertEquals(0, queue.size(), "1.12 emptied the queue after the layer");
        queue.addRenderChunk(new RenderChunk(null, null, 2), BlockRenderLayer.CUTOUT);
        queue.initialize(0.0, 0.0, 0.0);
        assertEquals(0, queue.size(), "a new view starts empty");
    }

    @Test
    void theGamesChangesReachTheFrustumAsBlockRanges() {
        java.util.List<int[]> marked = new java.util.ArrayList<>();
        ViewFrustum frustum = new ViewFrustum(null, 4, new RenderGlobal(null), null) {
            @Override
            public void markBlocksForUpdate(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean immediate) {
                marked.add(new int[] {minX, minY, minZ, maxX, maxY, maxZ, immediate ? 1 : 0});
                // a mod's own call from inside the hook marks the game's sections again: not passed on a second time
                super.markBlocksForUpdate(minX, minY, minZ, maxX, maxY, maxZ, immediate);
            }
        };
        frustum.mcc$gameMarked(-1, 4, 2, true);
        assertEquals(1, marked.size());
        assertEquals(java.util.List.of(-16, 64, 32, -1, 79, 47, 1), java.util.Arrays.stream(marked.get(0)).boxed().toList());
        frustum.updateChunkPositions(100.0, 100.0); // the game moves its sections; nothing to do
    }

    @Test
    void aSecondViewCompilesTheModsQueueAndFallsBackWithoutChosenChunks() throws Exception {
        RenderGlobal global = new RenderGlobal(null);
        RenderChunk chunk = new RenderChunk(null, global, 0);
        chunk.setPosition(0, 0, 0);
        global.chunksToUpdate.add(chunk);
        // the chunk's own section, made here as its factory asks for the render thread
        var make = org.kylebeep.legacyconnector.client.DetachedSection.class.getDeclaredConstructor(Object.class, int.class, int.class, int.class);
        make.setAccessible(true);
        var section = make.newInstance(chunk, 0, 0, 0);
        var field = RenderChunk.class.getDeclaredField("mcc$own");
        field.setAccessible(true);
        field.set(chunk, section);
        java.util.List<net.minecraft.client.renderer.chunk.SectionRenderDispatcher.RenderSection> game = new java.util.ArrayList<>();
        java.util.List<org.kylebeep.legacyconnector.client.DetachedSection> own = new java.util.ArrayList<>();
        assertFalse(SecondView1122.chosen(global, game, own), "no chunks chosen: the view picks its own");
        assertTrue(global.chunksToUpdate.isEmpty(), "queued chunks are taken for the frame");
        assertFalse(chunk.needsUpdate());
        assertTrue(game.isEmpty());
        assertEquals(java.util.List.of(section), own, "a queued chunk is compiled though the view does not show it");
    }
}
