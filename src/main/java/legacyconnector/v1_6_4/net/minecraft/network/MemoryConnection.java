package legacyconnector.v1_6_4.net.minecraft.network;

import legacyconnector.v1_7_10.net.minecraft.network.INetHandler;
import legacyconnector.v1_7_10.net.minecraft.network.NetworkManager;
import org.kylebeep.legacyconnector.v1_6_4.bridge.Manager164;

/** 1.6.4's connection of a single player game: client and server are in one process. Mods ask whether a manager is one of these. */
public class MemoryConnection extends Manager164 {
    public MemoryConnection(NetworkManager connection, INetHandler handler) {
        super(connection, handler);
    }
}
