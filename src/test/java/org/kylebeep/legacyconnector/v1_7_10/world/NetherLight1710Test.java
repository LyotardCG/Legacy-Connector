package org.kylebeep.legacyconnector.v1_7_10.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Nethers1710;

/** 1.7.10's Nether light belongs to the class WorldProviderHell; the layer gave it to the id -1, so a mod's own Nether was as dark as the overworld. */
class NetherLight1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aModsNetherKeepsTheNethersLight() {
        var own = new Nethers1710.Own();
        float[] table = own.table();
        assertEquals(0.1F, table[0], 1e-6F);
        assertEquals(1.0F, table[15], 1e-6F);
        float f = 1.0F - 7 / 15.0F;
        assertEquals((1.0F - f) / (f * 3.0F + 1.0F) * 0.9F + 0.1F, table[7], 1e-6F);
        assertEquals(0.1F, own.mcc$ambientLight(), 1e-6F, "what its dimension type is given");
    }

    @Test
    void theIdAloneGivesNoLight() {
        assertEquals(0.0F, new Nethers1710.Replaced().mcc$ambientLight(), 1e-6F);
    }
}
