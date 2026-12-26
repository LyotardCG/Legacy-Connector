package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.MapGenStructure;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnVillages1710;

/** Forge asked for each structure generator of the overworld ({@code InitMapGenEvent}); what a mod gives is hosted, a broken handler costs only its own. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class OwnVillages1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aModsVillagesAreFound() {
        assertTrue(MapGenStructures1710.replacements().isEmpty(), "the game's own are none");
        var handler = new OwnVillages1710.Handler();
        MinecraftForge.TERRAIN_GEN_BUS.register(handler);
        try {
            var found = MapGenStructures1710.replacements();
            assertEquals(1, found.size());
            assertEquals(OwnVillages1710.class, found.get(0).getClass());
        } finally {
            MinecraftForge.TERRAIN_GEN_BUS.unregister(handler);
        }
    }

    /** Two generators of one class and name; the second is made after the first has its place in the game (the key and the id are written into data). */
    @Test
    void aGeneratorFoundLaterTakesNoOthersKey() {
        MapGenStructure first = new OwnVillages1710(), second = new OwnVillages1710();
        int before = MapGenStructures1710.sources().size(); // other tests' generators
        try {
            MapGenStructures1710.trackForTest(first);
            var one = List.copyOf(MapGenStructures1710.sources()).get(before);
            MapGenStructures1710.trackForTest(second);
            var both = List.copyOf(MapGenStructures1710.sources());
            assertEquals(before + 2, both.size());
            assertSame(one, both.get(before));
            assertNotEquals(one.key(), both.get(before + 1).key());
            assertNotEquals(one.id(), both.get(before + 1).id());
        } finally {
            MapGenStructures1710.forgetForTest(first);
            MapGenStructures1710.forgetForTest(second);
        }
    }
}
