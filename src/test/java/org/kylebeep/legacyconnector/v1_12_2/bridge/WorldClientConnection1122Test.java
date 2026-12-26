package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.WorldClient;
import legacyconnector.v1_12_2.net.minecraft.client.network.NetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty;
import legacyconnector.v1_12_2.net.minecraft.world.GameType;
import legacyconnector.v1_12_2.net.minecraft.world.WorldSettings;
import legacyconnector.v1_12_2.net.minecraft.world.WorldType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code WorldClient.connection}: the connection the world came over; mods take a client world without one, or with another class, for a fake. */
class WorldClientConnection1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static WorldClient own(NetHandlerPlayClient handler) {
        return new WorldClient(handler, new WorldSettings(0L, GameType.SURVIVAL, false, false, WorldType.DEFAULT), 0, EnumDifficulty.NORMAL, null);
    }

    @Test
    void aWorldAModMakesKeepsTheHandlerItWasGiven() {
        NetHandlerPlayClient handler = new NetHandlerPlayClient(null, null, null, null);
        assertSame(handler, own(handler).connection);
        assertNull(own(null).connection);
    }

    @Test
    void theGamesWorldHasTheGamesConnection() throws Exception {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        var level = (net.minecraft.client.multiplayer.ClientLevel) ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(net.minecraft.client.multiplayer.ClientLevel.class);
        var client = net.minecraft.world.level.Level.class.getDeclaredField("isClientSide");
        ((sun.misc.Unsafe) unsafe.get(null)).putBoolean(level, ((sun.misc.Unsafe) unsafe.get(null)).objectFieldOffset(client), true);
        WorldClient world = new WorldClient(level);
        assertSame(NetHandlerPlayClient.mcc$INSTANCE, world.connection);
        assertSame(NetHandlerPlayClient.class, world.connection.getClass());
    }
}
