package org.kylepitcock.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The 1.7.10 fluid names follow what Tinkers' Construct 1.7.10 (GTNH build) registers in {@code TinkerSmeltery.preInit}. */
class TinkersStatics1710Test {
    @Test
    void fluidNamesOfTheHolders() {
        assertEquals("iron.molten", TinkersStatics1710.legacyFluidName("moltenIronFluid"));
        assertEquals("ardite.molten", TinkersStatics1710.legacyFluidName("moltenArditeFluid"));
        assertEquals("aluminumbrass.molten", TinkersStatics1710.legacyFluidName("moltenAlubrassFluid"));
        assertEquals("stone.seared", TinkersStatics1710.legacyFluidName("moltenStoneFluid"));
        assertEquals("emerald.liquid", TinkersStatics1710.legacyFluidName("moltenEmeraldFluid"));
        assertEquals("platinum.molten", TinkersStatics1710.legacyFluidName("moltenShinyFluid"));
        assertEquals("ender", TinkersStatics1710.legacyFluidName("moltenEnderFluid"));
        assertEquals("pigiron.molten", TinkersStatics1710.legacyFluidName("pigIronFluid"));
        assertNull(TinkersStatics1710.legacyFluidName("smeltery"));
        assertNull(TinkersStatics1710.legacyFluidName("moltenFluid"));
    }
}
