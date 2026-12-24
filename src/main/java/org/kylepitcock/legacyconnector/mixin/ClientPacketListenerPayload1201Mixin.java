package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyRawPayload;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code ClientPacketListener.handleCustomPayload(ClientboundCustomPayloadPacket)}, put back so that 1.20.1 mods' injections into it still have a
 * target ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}). 1.21.1 handles the packet in the parent class only; 1.20.1 mods that read their own
 * raw channels at the head of this method (packet id and bytes, translated by {@code FacadeCompat}) and cancel it saw every custom payload there. The method
 * hands the packet on to the parent as before, so nothing changes for a packet no mod takes.
 * <p>
 * {@link #lc$unownedPayload} is where Forge 1.20.1 ended a packet of a channel nobody owns: the "Unknown custom packet identifier" warning, a call mods
 * inject at to read their raw channels (translation moves those injectors here, S row). {@code LegacyRawPayload.handle} calls it once, on the game thread;
 * the warning goes to a silent logger, as 1.21.1 prints no such line. Applied before mods' mixins.
 */
@Mixin(value = ClientPacketListener.class, priority = 100)
public abstract class ClientPacketListenerPayload1201Mixin extends ClientCommonPacketListenerImpl implements LegacyRawPayload.ClientEnd {
    protected ClientPacketListenerPayload1201Mixin(Minecraft minecraft, Connection connection, CommonListenerCookie cookie) {
        super(minecraft, connection, cookie);
    }

    @Override
    public void handleCustomPayload(ClientboundCustomPayloadPacket packet) {
        super.handleCustomPayload(packet);
    }

    @Override
    public void lc$unownedPayload(ClientboundCustomPayloadPacket packet) {
        LegacyRawPayload.silentLogger().warn("Unknown custom packet identifier: {}", LegacyRawPayload.idOf(packet.payload()));
        LegacyRawPayload.ended();
    }
}
