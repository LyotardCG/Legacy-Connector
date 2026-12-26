package org.kylebeep.legacyconnector.v1_19_2.migrate;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;

/**
 * The type of {@code ClientboundCustomSoundPacket} in a mod's fields and lambdas (1.19.3 folded it into the sound packet). Nothing implements it: the constructor calls make the
 * packets of today, which the verifier lets through where an interface is named.
 */
public interface CustomSoundPacket1192 extends Packet<ClientGamePacketListener> {}
