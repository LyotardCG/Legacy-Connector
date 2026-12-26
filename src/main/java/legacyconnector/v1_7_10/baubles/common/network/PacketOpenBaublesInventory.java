package legacyconnector.v1_7_10.baubles.common.network;

import io.netty.buffer.ByteBuf;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.IMessage;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.simpleimpl.MessageContext;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/** Baubles' "open my baubles" request (client to server): opens the screen that shows the slots now, Curios'. */
public class PacketOpenBaublesInventory implements IMessage, IMessageHandler<PacketOpenBaublesInventory, IMessage> {
    public PacketOpenBaublesInventory() {
    }

    public PacketOpenBaublesInventory(EntityPlayer player) {
    }

    @Override
    public void toBytes(ByteBuf buffer) {
    }

    @Override
    public void fromBytes(ByteBuf buffer) {
    }

    @Override
    public IMessage onMessage(PacketOpenBaublesInventory message, MessageContext ctx) {
        var player = ctx.getServerHandler().playerEntity.mcc$serverPlayer();
        player.server.execute(() -> org.kylebeep.legacyconnector.compat.curios.CuriosScreen.open(player));
        return null;
    }
}
