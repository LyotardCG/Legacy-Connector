package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_6_4.cpw.mods.fml.common.network.NetworkMod;
import legacyconnector.v1_6_4.cpw.mods.fml.common.network.NetworkModHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.ModContainer;
import org.junit.jupiter.api.Test;

/** FML's record of a networked mod answers the {@code @NetworkMod} it was made with. */
class NetworkModHandler164Test {
    @NetworkMod(channels = {"X"}, clientSideRequired = true)
    static class Networked {}

    @Test
    void theRecordKnowsItsAnnotation() {
        NetworkMod annotation = Networked.class.getAnnotation(NetworkMod.class);
        NetworkModHandler handler = new NetworkModHandler((ModContainer) null, annotation);
        assertSame(annotation, handler.getMod());
        assertEquals("X", handler.getMod().channels()[0]);
        assertTrue(handler.isNetworkMod());
        NetworkModHandler none = new NetworkModHandler((ModContainer) null, null);
        assertNull(none.getMod());
        assertFalse(none.isNetworkMod());
    }
}
