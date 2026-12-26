package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.ChunkPrimer;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.IChunkProvider;
import legacyconnector.v1_12_2.net.minecraft.world.gen.IChunkGenerator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.PlainKinds1122;

/** Chunks of a mod's own world are decorated once their neighbours are there. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class ChunkPopulate1122Test {
    private final Map<List<Integer>, Chunk> chunks = new HashMap<>();
    private final List<String> log = new ArrayList<>();
    private final IChunkProvider provider = answering(IChunkProvider.class);
    private final IChunkGenerator generator = answering(IChunkGenerator.class);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @SuppressWarnings("unchecked")
    private <T> T answering(Class<T> type) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (self, method, args) -> switch (method.getName()) {
            case "getLoadedChunk" -> chunks.get(List.of(args[0], args[1]));
            case "populate" -> {
                log.add("decorate " + args[0] + " " + args[1]);
                yield null;
            }
            case "generateStructures" -> log.add("structures " + args[1] + " " + args[2]);
            default -> null;
        });
    }

    private Chunk load(PlainKinds1122.Notes world, int x, int z) {
        Chunk chunk = new Chunk(world, new ChunkPrimer(), x, z);
        chunks.put(List.of(x, z), chunk);
        chunk.populate(provider, generator);
        return chunk;
    }

    @Test
    void aSquareOfFourDecoratesItsFirst() throws Exception {
        var world = Allocated.of(PlainKinds1122.Notes.class).reset();
        Chunk first = load(world, 0, 0);
        load(world, 1, 0);
        load(world, 0, 1);
        assertEquals(List.of(), log);
        load(world, 1, 1);
        assertEquals(List.of("decorate 0 0"), log, "whichever chunk of the four comes last");
        assertTrue(first.isTerrainPopulated());
        log.clear();
        first.populate(generator);
        assertEquals(List.of("structures 0 0"), log, "decorated once, structures are asked again");
        log.clear();
        load(world, 2, 1);
        load(world, 2, 0);
        assertEquals(List.of("decorate 1 0"), log, "the west neighbour was waiting for its east");
        log.clear();
        load(world, -1, 1);
        load(world, -1, 0);
        assertEquals(List.of("decorate -1 0"), log);
    }
}
