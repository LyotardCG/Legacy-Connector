package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.world.level.Level;

/** The client's level, for helpers that also run on a dedicated server. */
final class ClientLevels1152 {
    private ClientLevels1152() {}

    static Level level() {
        return net.minecraft.client.Minecraft.getInstance().level;
    }
}
