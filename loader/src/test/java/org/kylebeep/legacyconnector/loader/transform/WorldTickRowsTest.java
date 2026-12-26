package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Forge posted the level tick for the client's level from 1.18 on; the mods of older versions listen to an event of their own. */
class WorldTickRowsTest {
    @Test
    void modsBefore118ListenToTheServerEvent() {
        String event = "net/minecraftforge/event/TickEvent$WorldTickEvent", server = "org/kylebeep/legacyconnector/v1_17_1/migrate/WorldTick1171";
        for (String v : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1"}) {
            assertEquals(server, Forge1201Transformer.forgeClasses(v).get(event), v);
        }
        assertEquals(server, Forge1201Transformer.forgeClasses("1.13.2").get("net/minecraftforge/fml/common/gameevent/TickEvent$WorldTickEvent"));
        assertEquals("net/minecraftforge/event/TickEvent$LevelTickEvent", Forge1201Transformer.forgeClasses("1.18.2").get(event));
    }
}
