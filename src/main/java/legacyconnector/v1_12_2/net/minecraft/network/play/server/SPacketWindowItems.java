package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/** All slots of an open container. */
public class SPacketWindowItems implements Packet<INetHandlerPlayClient> {
    private int windowId;
    private List<ItemStack> itemStacks;

    public SPacketWindowItems() {
    }

    public SPacketWindowItems(int windowIdIn, NonNullList<ItemStack> stacks) {
        this(windowIdIn, (List<ItemStack>) stacks);
    }

    /** 1.8 to 1.10: any list, null for an empty slot. */
    public SPacketWindowItems(int windowIdIn, List<ItemStack> stacks) {
        windowId = windowIdIn;
        itemStacks = NonNullList.withSize(stacks.size(), ItemStack.EMPTY);
        for (int i = 0; i < itemStacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            if (stack != null) itemStacks.set(i, stack.copy());
        }
    }

    public int getWindowId() {
        return windowId;
    }

    public List<ItemStack> getItemStacks() {
        if (mcc$array != null) {
            for (int i = 0; i < mcc$array.length; i++) itemStacks.set(i, mcc$array[i] == null ? ItemStack.EMPTY : mcc$array[i]);
        }
        return itemStacks;
    }

    /** The stacks as 1.8 to 1.10 held them, null for an empty slot; from its first request on, this array is what counts. */
    private ItemStack[] mcc$array;

    public ItemStack[] mcc$array() {
        if (mcc$array == null && itemStacks != null) {
            ItemStack[] stacks = new ItemStack[itemStacks.size()];
            for (int i = 0; i < stacks.length; i++) stacks[i] = itemStacks.get(i).isEmpty() ? null : itemStacks.get(i);
            mcc$array = stacks;
        }
        return mcc$array;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        windowId = buf.readUnsignedByte();
        int count = buf.readShort();
        mcc$array = null;
        itemStacks = NonNullList.withSize(count, ItemStack.EMPTY);
        for (int i = 0; i < count; i++) itemStacks.set(i, buf.readItemStack());
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        List<ItemStack> itemStacks = getItemStacks();
        buf.writeByte(windowId);
        buf.writeShort(itemStacks.size());
        for (ItemStack stack : itemStacks) buf.writeItemStack(stack);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleWindowItems(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        List<ItemStack> itemStacks = getItemStacks();
        if (itemStacks == null) return null;
        // slot by slot: the modern packet for the whole window also replaces the stack on the cursor, which this one says nothing about
        java.util.List<net.minecraft.network.protocol.Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>> slots = new java.util.ArrayList<>();
        for (int i = 0; i < itemStacks.size(); i++) {
            slots.add(new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(windowId, 0, i,
                    org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(itemStacks.get(i))));
        }
        return new net.minecraft.network.protocol.game.ClientboundBundlePacket(slots);
    }
}
