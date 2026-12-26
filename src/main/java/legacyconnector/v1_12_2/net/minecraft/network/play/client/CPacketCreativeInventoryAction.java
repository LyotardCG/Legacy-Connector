package legacyconnector.v1_12_2.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;

/** A creative player puts a stack into a slot (-1 drops it). */
public class CPacketCreativeInventoryAction implements Packet<INetHandlerPlayServer> {
    private int slotId;
    private ItemStack stack = ItemStack.EMPTY;

    public CPacketCreativeInventoryAction() {
    }

    public CPacketCreativeInventoryAction(int slotIdIn, ItemStack stackIn) {
        this.slotId = slotIdIn;
        this.stack = stackIn == null ? ItemStack.EMPTY : stackIn.copy();
    }

    public int getSlotId() {
        return slotId;
    }

    public ItemStack getStack() {
        return stack;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        slotId = buf.readShort();
        stack = buf.readItemStack();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeShort(slotId);
        buf.writeItemStack(stack);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        return new net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket(slotId, org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(stack));
    }

    /** Handled by the modern server as the modern packet. */
    @Override
    public void processPacket(INetHandlerPlayServer handler) {
    }
}
