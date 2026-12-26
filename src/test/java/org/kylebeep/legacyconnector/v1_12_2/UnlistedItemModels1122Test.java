package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import org.junit.jupiter.api.Test;

/** Models a mod registered for metadata values its item does not list (the paint on a brush) are chosen per stack. */
class UnlistedItemModels1122Test {
    @Test void anUnlistedValueAddsItsModelAfterTheListedOne() {
        var registered = new TreeMap<>(Map.of(0, "brush", 1, "brush_dyed", 2, "brush_dyed", 3, "brush_wet"));
        assertEquals(List.of("brush", "brush_dyed", "brush_wet"), ModelLoader.mcc$unlistedModels(registered, Set.of(0)));
    }

    @Test void anItemWhoseModelsAreAllListedIsLeftAlone() {
        assertEquals(List.of(), ModelLoader.mcc$unlistedModels(new TreeMap<>(Map.of(0, "a", 1, "b")), Set.of(0, 1)));
        assertEquals(List.of(), ModelLoader.mcc$unlistedModels(new TreeMap<>(Map.of(0, "a", 1, "a")), Set.of(0)), "the same model for every value");
        assertEquals(List.of(), ModelLoader.mcc$unlistedModels(new TreeMap<>(Map.of(1, "b")), Set.of(0)), "the listed value has no model of its own");
    }
}
