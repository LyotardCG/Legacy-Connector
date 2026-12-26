package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_7_10.net.minecraft.network.play.server.S34PacketMaps;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A map packet a mod sends as it is ends in the client's data of that map, which the mod's map item draws. */
class Maps1710Test {
    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
    }

    @Test
    void theClientKeepsWhatThePacketsSay() {
        var world = new World(null, "test", null, (legacyconnector.v1_7_10.net.minecraft.world.WorldProvider) null, null) {};
        World.mcc$get$mapStorage(world).mcc$forget();
        // scale, then a column at x 5 from z 9 down
        var map = Maps1710.apply(Maps1710.write(new S34PacketMaps(300, new byte[] {2, 3})), world);
        assertSame(map, Maps1710.apply(Maps1710.write(new S34PacketMaps(300, new byte[] {0, 5, 9, 42, 43})), world));
        assertEquals(3, map.scale);
        assertEquals(42, map.colors[5 + 9 * 128]);
        assertEquals(43, map.colors[5 + 10 * 128]);
        assertEquals("map_300", map.mapName);
        assertSame(map, world.loadItemData(map.getClass(), "map_300"));

        World.mcc$get$mapStorage(world).mcc$forget();
        assertNotSame(map, Maps1710.apply(Maps1710.write(new S34PacketMaps(300, new byte[] {2, 1})), world), "another world's map");
    }
}
