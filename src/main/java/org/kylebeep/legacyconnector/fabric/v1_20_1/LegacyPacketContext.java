package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.util.thread.BlockableEventLoop;
import net.minecraft.world.entity.player.Player;

/** Fabric API's {@code PacketContext} of networking v0: who a message is for and where its work is done. */
public interface LegacyPacketContext {
    Player getPlayer();

    BlockableEventLoop<?> getTaskQueue();
}
