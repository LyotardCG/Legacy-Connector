package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.net.minecraft.world.storage.MapData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Helpers for members of 1.2.5 to 1.5.2 whose shape changed: icon names, slot sheets, a map's markers, the fire ticks. */
class StandInHelpers147Test {
    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void liquidsAndWireByTheTextureNamesOf15() {
        assertEquals("water_still", Redirects147.liquidIconName("water"));
        assertEquals("lava_still", Redirects147.liquidIconName("lava"));
        assertEquals("lava_flow", Redirects147.liquidIconName("lava_flow"));
        assertNull(Redirects147.liquidIconName("milk"));
        assertNull(Redirects147.redstoneWireIcon("dust"));
    }

    @Test
    void aSlotsSheetIsAnAtlasAndBack() {
        assertEquals("textures/atlas/blocks.png", ((ResourceLocation) Redirects147.sheetLocation("/terrain.png")).getResourcePath());
        assertEquals("textures/atlas/items.png", ((ResourceLocation) Redirects147.sheetLocation("/gui/items.png")).getResourcePath());
        assertEquals("mod/sheet.png", ((ResourceLocation) Redirects147.sheetLocation("/mod/sheet.png")).getResourcePath());
        assertNull(Redirects147.sheetLocation(null));
        assertEquals("/terrain.png", Redirects147.sheetPath(new ResourceLocation("textures/atlas/blocks.png")));
        assertEquals("/gui/items.png", Redirects147.sheetPath(new ResourceLocation("textures/atlas/items.png")));
    }

    @Test
    void theMarkersOfAMapAsTheListTheyWere() {
        MapData data = new MapData("map_0");
        data.playersVisibleOnMap.put("a", "first");
        data.playersVisibleOnMap.put("b", "second");
        List<Object> markers = Redirects125.mapMarkers(data);
        assertEquals(List.of("first", "second"), new ArrayList<>(markers));
        markers.add("third");
        assertEquals("third", markers.get(2));
        assertEquals("first", markers.remove(0));
        assertEquals(2, data.playersVisibleOnMap.size());
        markers.clear();
        assertTrue(data.playersVisibleOnMap.isEmpty());
    }

    /** The linker finds the accessors of a phantom field by these names. */
    @Test
    void theFireTicksHaveAccessors() throws Exception {
        assertEquals(int.class, Entity.class.getMethod("mcc$get$fire", Entity.class).getReturnType());
        Entity.class.getMethod("mcc$set$fire", Entity.class, int.class);
    }
}
