package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** What a mod gets from {@code ChunkDataEvent.getData()}: up to 1.15.2 the loading event had the Level tag itself, up to 1.17.1 the root with it, then the root of today. */
class ChunkDataRowsTest {
    @Test
    void eachVersionGetsItsOwnShape() {
        for (String event : new String[] {"", "$Load", "$Save"}) {
            String call = "net/neoforged/neoforge/event/level/ChunkDataEvent" + event + ".getData()Lnet/minecraft/nbt/CompoundTag;";
            String helper = "org/kylebeep/legacyconnector/core/ChunkLevelTag.";
            for (String v : new String[] {"1.14.4", "1.15.2"}) assertEquals(helper + "dataTo1152", ForgeApiRewrites1201.table(v).get(call), v + event);
            assertEquals(helper + "data1165", ForgeApiRewrites1201.table("1.16.5").get(call), event);
            assertEquals(helper + "data", ForgeApiRewrites1201.table("1.17.1").get(call), event);
            for (String v : new String[] {"1.18.2", "1.19.2"}) assertNull(ForgeApiRewrites1201.table(v).get(call), v + event);
        }
    }
}
