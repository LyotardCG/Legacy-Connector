package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_15_2.migrate.Misc1152;

/** Only a legacy "game won" packet with parameter 0 is the return without credits; the game's own packet with 0 shows them. */
class WinGameReturnTest {
    @Test
    void onlyTheFormWithoutCredits() {
        assertTrue(WinGameReturn.is(WinGameReturn.packet(ClientboundGameEventPacket.WIN_GAME, 0)));
        assertFalse(WinGameReturn.is(WinGameReturn.packet(ClientboundGameEventPacket.WIN_GAME, 1)));
        assertFalse(WinGameReturn.is(new ClientboundGameEventPacket(ClientboundGameEventPacket.WIN_GAME, 0)));
        assertEquals(0, WinGameReturn.packet(ClientboundGameEventPacket.RAIN_LEVEL_CHANGE, 0).getParam());
    }

    /** 1.15's packets by number carry the game's own type objects, which the client compares. */
    @Test
    void numbersAreTheGamesTypes() {
        assertSame(ClientboundGameEventPacket.WIN_GAME, Misc1152.gameEventType(4));
        assertSame(ClientboundGameEventPacket.START_RAINING, Misc1152.gameEventType(1));
        assertSame(ClientboundGameEventPacket.IMMEDIATE_RESPAWN, Misc1152.gameEventType(11));
    }
}
