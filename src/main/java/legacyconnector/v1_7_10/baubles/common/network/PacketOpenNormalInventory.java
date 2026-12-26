package legacyconnector.v1_7_10.baubles.common.network;

import io.netty.buffer.ByteBuf;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.IMessage;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.MessageContext;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/** Baubles' "back to the normal inventory" notice (client to server): the open container is closed for the player's own; the client opens its screen itself. */
public class PacketOpenNormalInventory implements IMessage, IMessageHandler<PacketOpenNormalInventory, IMessage> {
    public PacketOpenNormalInventory() {
    }

    public PacketOpenNormalInventory(EntityPlayer player) {
    }

    @Override
    public void toBytes(ByteBuf buffer) {
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
    }

    @Override
    public IMessage onMessage(PacketOpenNormalInventory message, MessageContext ctx) {
        var player = ctx.getServerHandler().playerEntity.mcc$serverPlayer();
        player.server.execute(player::doCloseContainer);
        return null;
    }
}
