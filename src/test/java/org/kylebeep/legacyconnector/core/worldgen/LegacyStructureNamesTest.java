package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Structures of old mods are named as a modern mod names them, and the names older builds wrote into chunks lead to them. */
class LegacyStructureNamesTest {
    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    @Test
    void namesAreInSnakeCase() {
        assertEquals("aby_stronghold", LegacyStructureNames.snake("AbyStronghold"));
        assertEquals("tf_hill", LegacyStructureNames.snake("TFHill"));
        assertEquals("old_mine", LegacyStructureNames.snake("Old Mine!"));
        assertEquals("villagers", LegacyStructureNames.snake("villagers"));
    }

    @Test
    void theOldNameLeadsToTheNewOne() {
        Set<ResourceLocation> used = new HashSet<>();
        for (String expected : List.of("m1:old_mine", "m1:old_mine_2")) {
            ResourceLocation now = LegacyStructureNames.id("m1", "old_mine", "oldmine", used::contains);
            assertEquals(id(expected), now);
            used.add(now);
        }
        assertEquals(id("m1:old_mine"), LegacyStructureNames.current(id("m1:legacy/oldmine")));
        assertEquals(id("m1:old_mine_2"), LegacyStructureNames.current(id("m1:legacy/oldmine_2")));
        assertEquals(id("m1:other"), LegacyStructureNames.current(id("m1:other")));
        assertEquals(id("m1:unnamed"), LegacyStructureNames.id("m1", "", "unnamed", used::contains));
    }

    @Test
    void numberedKindsOfOneBuildingShareItsTags() {
        var ids = List.of(id("m:a_house1"), id("m:a_house2"), id("m:tower"), id("m:tower_2"), id("m:shrine7"), id("m:pit1"), id("m:pit2"));
        var buildings = LegacyStructureNames.buildings(ids, o -> o.equals(id("m:pit")));
        assertEquals(id("m:a_house"), buildings.get(id("m:a_house1")));
        assertEquals(id("m:a_house"), buildings.get(id("m:a_house2")));
        assertEquals(id("m:tower"), buildings.get(id("m:tower")));
        assertEquals(id("m:tower"), buildings.get(id("m:tower_2")));
        assertEquals(id("m:shrine7"), buildings.get(id("m:shrine7")), "one kind only");
        assertEquals(id("m:pit1"), buildings.get(id("m:pit1")), "the name is another structure's");
        assertEquals(id("m:has_structure/a_house"), LegacyStructureNames.biomes(buildings.get(id("m:a_house2"))));
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        LegacyStructureNames.tags(buildings, out);
        assertEquals("{\"values\":[\"m:a_house1\",\"m:a_house2\"]}", new String(out.get("data/m/tags/worldgen/structure/a_house.json").get()));
        assertEquals(5, out.size());
    }

    @Test
    void piecesBelongToTheirBuilding() {
        assertEquals("x.StructureAbyStrongholdPieces", LegacyStructureClasses.building("x.StructureAbyStrongholdPieces$ChestCorridor"));
        assertNull(LegacyStructureClasses.building("x.ComponentWitchHut"));
        assertNull(LegacyStructureClasses.building("x.Houses$Small"), "a class of several buildings");
        assertEquals("aby_stronghold_pieces_chest_corridor", LegacyStructureClasses.name("abyssalcraft", "x.StructureAbyStrongholdPieces$ChestCorridor"));
        assertEquals("witch_hut", LegacyStructureClasses.name("witchery", "x.ComponentWitchHut"));
        assertEquals("mound", LegacyStructureClasses.name("thaumcraft", "x.WorldGenMound"));
    }
}
