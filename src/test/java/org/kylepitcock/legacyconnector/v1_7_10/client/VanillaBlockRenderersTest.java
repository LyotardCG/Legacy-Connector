package org.kylepitcock.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.junit.jupiter.api.Test;

class VanillaBlockRenderersTest {
    @Test
    void registryMapsTypesToHandlers() {
        // every type 1.7.10's RenderBlocks dispatcher draws that no static model shows (1, 6, 22, 27 and 40 are models)
        assertEquals(Set.of(2, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 23, 24, 25, 26, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 38,
                39, 41), VanillaBlockRenderers.handledTypes());
        assertNotNull(VanillaBlockRenderers.forRenderType(32));
        assertNotNull(VanillaBlockRenderers.forRenderType(7));
        assertSame(VanillaBlockRenderers.forRenderType(18), VanillaBlockRenderers.forRenderType(41));
        assertNotSame(VanillaBlockRenderers.forRenderType(7), VanillaBlockRenderers.forRenderType(18));
        assertNotNull(VanillaBlockRenderers.forRenderType(26));
        assertNull(VanillaBlockRenderers.forRenderType(0));
        assertNull(VanillaBlockRenderers.forRenderType(-1));
        assertNull(VanillaBlockRenderers.forRenderType(1000));
    }

    @Test
    void unhandledVanillaTypesAreTheOnesNoModelOrHandlerDraws() {
        // every vanilla type has a static model or a built-in handler
        for (int type = -1; type <= 41; type++) assertFalse(VanillaBlockRenderers.isUnhandledVanillaType(type), "type " + type);
        // a mod's own ids are not vanilla types
        assertFalse(VanillaBlockRenderers.isUnhandledVanillaType(42));
        assertFalse(VanillaBlockRenderers.isUnhandledVanillaType(4000));
    }
}
