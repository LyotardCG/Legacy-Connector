package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;

/**
 * The type of {@code ClientboundSetTitlesPacket} in a mod's fields and lambdas (1.17 split it into one packet for each kind). Nothing implements it: the constructor calls make the
 * packets of today, which the verifier lets through where an interface is named.
 */
public interface TitlesPacket1165 extends Packet<ClientGamePacketListener> {}
