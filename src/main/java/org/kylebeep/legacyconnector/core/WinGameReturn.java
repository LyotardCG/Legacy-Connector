package org.kylebeep.legacyconnector.core;

import net.minecraft.network.protocol.game.ClientboundGameEventPacket;

/**
 * The game event packet "game won" of 1.9 to 1.20.1. Its parameter said what the client shows: 1 the end poem and credits, 0 (the player has seen them) the
 * loading screen at once. 1.21.1 only sends it for the credits and shows them whatever the parameter is. Mods sent the 0 form before they moved a player to
 * another dimension themselves (every generated mod's teleport procedure does), so the poem opened until the new level's packets arrived. The layer sends that
 * form with a parameter the game does not use, and its client answers it as 1.20.1's did ({@code ClientPacketListenerWinGameReturnLegacyMixin}).
 */
public final class WinGameReturn {
    private WinGameReturn() {}

    /** Neither 0 nor 1: a 1.20.1 client did nothing for it, and 1.21.1 only sends 0. */
    static final float PARAM = -1.0F;

    /** The packet a legacy mod builds (call table). */
    public static ClientboundGameEventPacket packet(ClientboundGameEventPacket.Type type, float param) {
        return new ClientboundGameEventPacket(type, type == ClientboundGameEventPacket.WIN_GAME && Math.floor(param + 0.5F) == 0 ? PARAM : param);
    }

    public static boolean is(ClientboundGameEventPacket packet) {
        return packet.getEvent() == ClientboundGameEventPacket.WIN_GAME && packet.getParam() == PARAM;
    }
}
