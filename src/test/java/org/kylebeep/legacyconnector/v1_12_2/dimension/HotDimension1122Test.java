package org.kylebeep.legacyconnector.v1_12_2.dimension;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.WorldProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.HotProviders1122;

/** Water evaporates where a mod's provider says so: in the generated dimension type and for legacy code that asks the world. */
class HotDimension1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void initSaysThatWaterVaporizes() {
        assertTrue(Dimensions1122.initVaporizesWater(HotProviders1122.Desert.class));
        assertTrue(Dimensions1122.initVaporizesWater(HotProviders1122.Below.class), "through super.init()");
        assertTrue(Dimensions1122.initClearsSkyLight(HotProviders1122.Below.class), "through super.init()");
        assertFalse(Dimensions1122.initVaporizesWater(HotProviders1122.Plain.class));
        assertTrue(Dimensions1122.dimensionType(true, 0.0F, true, true).get("ultrawarm").getAsBoolean());
        assertFalse(Dimensions1122.dimensionType(true, 0.0F, true).get("ultrawarm").getAsBoolean());
    }

    @Test
    void theWorldAsksItsProvider() throws Exception {
        World world = Allocated.of(legacyconnector.v1_12_2.net.minecraft.world.WorldServer.class);
        Allocated.set(world, World.class, "mcc$provider", new HotProviders1122.Plain());
        assertFalse(WorldProvider.mcc$waterVaporizes(world));
        Allocated.set(world, World.class, "mcc$provider", new HotProviders1122.Plain().hot());
        assertTrue(WorldProvider.mcc$waterVaporizes(world));
        assertFalse(WorldProvider.mcc$waterVaporizes(null));
    }
}
