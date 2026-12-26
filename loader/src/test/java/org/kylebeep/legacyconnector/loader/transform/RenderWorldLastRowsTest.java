package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The end of the world's drawing had another origin or matrix in each of these versions, so each has its own event class. */
class RenderWorldLastRowsTest {
    @Test
    void eachVersionGetsItsEvent() {
        String event = "net/minecraftforge/client/event/RenderWorldLastEvent", layer = "org/kylebeep/legacyconnector/";
        assertEquals(layer + "v1_13_2/client/RenderWorldLast1132", Forge1201Transformer.forgeClasses("1.13.2").get(event));
        assertEquals(layer + "v1_14_4/client/RenderWorldLast1144", Forge1201Transformer.forgeClasses("1.14.4").get(event));
        for (String v : new String[] {"1.15.2", "1.16.5", "1.17.1"}) {
            assertEquals(layer + "v1_18_2/client/RenderLevelLast1182", Forge1201Transformer.forgeClasses(v).get(event), v);
        }
    }
}
