package org.kylebeep.legacyconnector.v1_16_5.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What colour a mod's sky, cloud or weather handler leaves set reached the terrain from 1.17 on only. */
class HandlerColour1165Test {
    @Test
    void onlyHandlersOfFixedColourVersionsAreCleanedUpAfter() {
        Object plain = new Object();
        assertTrue(Sky1165.keepsNoColour("1.16.5", plain));
        assertFalse(Sky1165.keepsNoColour("1.17.1", plain));
        assertFalse(Sky1165.keepsNoColour("1.18.2", plain));
        assertFalse(Sky1165.keepsNoColour("", plain));
        ISkyRenderHandler1165 older = (ISkyRenderHandler1165 & Sky1165.Older) (ticks, partial, pose, level, minecraft) -> {};
        assertTrue(Sky1165.keepsNoColour("", older));
    }
}
