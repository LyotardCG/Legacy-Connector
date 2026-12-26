package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/** The 1.20.1 method of Fabric API's {@code ExtendedScreenHandlerFactory}: a menu provider writes what the client needs to open the screen. */
public interface LegacyScreenOpeningData {
    void writeScreenOpeningData(ServerPlayer player, FriendlyByteBuf buf);
}
