package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_20_1.net.minecraftforge.network.NetworkHooks;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyRawPayload;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1's {@code ServerGamePacketListenerImpl.handleCustomPayload(packet)} ended a packet of a channel nobody owns at
 * {@code NetworkHooks.onCustomPayload(packet, connection)} on the game thread, a call mods inject at to read their raw channels. 1.21.1's (NeoForge) method
 * only calls the parent and is left as it is. {@link #lc$unownedPayload} makes the old call (the shim answers false, as Forge did for a channel without
 * owner); translation moves mods' injectors at that call here (S row of {@code forward/1.20.1/mixin-targets.tsv}) and {@code LegacyRawPayload.handle}
 * calls it once per such packet, on the game thread. Applied before mods' mixins.
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 100)
public abstract class ServerPacketListenerPayload1201Mixin extends ServerCommonPacketListenerImpl implements LegacyRawPayload.ServerEnd {
    protected ServerPacketListenerPayload1201Mixin(MinecraftServer server, Connection connection, CommonListenerCookie cookie) {
        super(server, connection, cookie);
    }

    @Override
    public void lc$unownedPayload(ServerboundCustomPayloadPacket packet) {
        NetworkHooks.onCustomPayload(null, this.connection);
        LegacyRawPayload.ended();
    }
}
