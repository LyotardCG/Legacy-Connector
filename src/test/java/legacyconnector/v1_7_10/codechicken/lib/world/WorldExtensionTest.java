package legacyconnector.v1_7_10.codechicken.lib.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.chunk.Chunk;
import org.junit.jupiter.api.Test;

/** The life of a chunk's extension: every event brings another view of the chunk, and the save follows the unload. */
class WorldExtensionTest {
    private final List<String> calls = new ArrayList<>();
    private final WorldExtension world = new WorldExtension(null) {};

    private static Chunk view(int x, int z) {
        return new Chunk(null, x, z);
    }

    private ChunkExtension add(Chunk chunk) {
        ChunkExtension e = new ChunkExtension(chunk, world) {
            @Override
            public void load() {
                calls.add("load");
            }

            @Override
            public void unload() {
                calls.add("unload");
            }

            @Override
            public void saveData(NBTTagCompound tag) {
                calls.add("save");
            }
        };
        world.addChunk(e);
        return e;
    }

    @Test
    void anotherViewOfTheChunkFindsItsExtension() {
        ChunkExtension e = add(view(-3, 7));
        Chunk later = view(-3, 7);
        world.loadChunk(later);
        assertSame(later, e.chunk);
        assertSame(e, world.getChunkExtension(-3, 7));
        assertNull(world.getChunkExtension(7, -3));
        world.unloadChunk(view(-3, 7));
        world.unloadChunk(view(-3, 7));
        assertNull(world.getChunkExtension(-3, 7));
        world.saveChunkData(view(-3, 7), null);
        assertEquals(List.of("load", "unload", "save"), calls);
        assertTrue(world.mcc$unloaded(view(-3, 7)));
    }

    @Test
    void whatIsLeftOfAnUnloadedChunkIsReplacedAndSwept() {
        add(view(1, 1));
        world.loadChunk(view(1, 1));
        world.unloadChunk(view(1, 1));
        assertFalse(world.containsChunk(view(1, 1)));
        ChunkExtension second = add(view(1, 1));
        world.loadChunk(view(1, 1));
        add(view(2, 2)); // read from the save, never part of the world
        add(view(3, 3)); // the same, but its chunk is still held
        world.mcc$sweep(e -> e.coord.chunkXPos == 3);
        assertSame(second, world.getChunkExtension(1, 1));
        assertNull(world.getChunkExtension(2, 2));
        assertTrue(world.containsChunk(view(3, 3)));
    }

    @Test
    void anExtensionEqualsItsCoordinates() {
        ChunkExtension e = add(view(-1, 5));
        assertEquals(e, new ChunkExtension(view(-1, 5), world) {});
        assertTrue(e.equals(e.coord));
        assertTrue(e.equals(-1L << 32 | 5));
    }
}
