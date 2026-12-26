package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** After a respawn a mod asked for, the connection serves the new player. */
class AskedRespawnTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static ServerPlayer player(ServerGamePacketListenerImpl connection) throws ReflectiveOperationException {
        var player = Allocated.of(ServerPlayer.class);
        player.connection = connection;
        return player;
    }

    @Test
    void theConnectionServesTheNewPlayer() throws ReflectiveOperationException {
        var connection = Allocated.of(ServerGamePacketListenerImpl.class);
        var before = player(connection);
        connection.player = before;
        var now = player(connection);
        AskedRespawn.takeOver(before, now);
        assertSame(now, connection.player);
    }

    @Test
    void aConnectionThatServesSomebodyElseIsLeftAlone() throws ReflectiveOperationException {
        var connection = Allocated.of(ServerGamePacketListenerImpl.class);
        var other = player(connection);
        connection.player = other;
        AskedRespawn.takeOver(player(connection), player(connection));
        assertSame(other, connection.player);
        AskedRespawn.takeOver(player(null), player(null)); // a fake player without a connection
    }
}
