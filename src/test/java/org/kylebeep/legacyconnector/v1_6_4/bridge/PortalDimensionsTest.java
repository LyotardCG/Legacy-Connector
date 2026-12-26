package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_7_10.net.minecraft.world.Teleporter;
import org.junit.jupiter.api.Test;

class PortalDimensionsTest {
    /** As the linker leaves a 1.0 teleporter: its {@code super()} passes no world. */
    static class ModTeleporter extends Teleporter {
        ModTeleporter() {
            super(null);
        }
    }

    static class NeedsAWorld extends Teleporter {
        NeedsAWorld(Object world) {
            super(null);
        }
    }

    @Test
    void theModsTeleporterIsMadeAnew() {
        assertInstanceOf(ModTeleporter.class, PortalDimensions.teleporter(ModTeleporter.class));
        assertNull(PortalDimensions.teleporter(null));
        assertNull(PortalDimensions.teleporter(Teleporter.class), "the game's built a nether portal, which leads to the nether");
        assertNull(PortalDimensions.teleporter(String.class));
        assertNull(PortalDimensions.teleporter(NeedsAWorld.class));
    }
}
