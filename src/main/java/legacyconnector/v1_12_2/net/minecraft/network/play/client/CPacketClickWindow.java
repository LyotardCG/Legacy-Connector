package legacyconnector.v1_12_2.net.minecraft.network.play.client;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.inventory.ClickType;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayServer;

/** The player clicks a slot of the open container. */
public class CPacketClickWindow implements Packet<INetHandlerPlayServer> {
    private int windowId;
    private int slotId;
    private int packedClickData;
    private short actionNumber;
    private ItemStack clickedItem = ItemStack.EMPTY;
    private ClickType mode;

    public CPacketClickWindow() {
    }

    public CPacketClickWindow(int windowIdIn, int slotIdIn, int usedButtonIn, ClickType modeIn, ItemStack clickedItemIn, short actionNumberIn) {
        windowId = windowIdIn;
        slotId = slotIdIn;
        packedClickData = usedButtonIn;
        clickedItem = clickedItemIn == null ? ItemStack.EMPTY : clickedItemIn.copy(); // null: 1.8's empty stack
        actionNumber = actionNumberIn;
        mode = modeIn;
    }

    /** 1.8: the kind of click by its number. */
    public CPacketClickWindow(int windowIdIn, int slotIdIn, int usedButtonIn, int modeIn, ItemStack clickedItemIn, short actionNumberIn) {
        this(windowIdIn, slotIdIn, usedButtonIn, ClickType.values()[modeIn], clickedItemIn, actionNumberIn);
    }

    /** 1.8: the number of the kind of click (0 pick up, 1 shift, 2 number key, 3 middle button, 4 drop, 5 drag, 6 double click). */
    public int getMode() {
        return mode == null ? 0 : mode.ordinal();
    }

    public int getWindowId() {
        return windowId;
    }

    public int getSlotId() {
        return slotId;
    }

    public int getUsedButton() {
        return packedClickData;
    }

    public short getActionNumber() {
        return actionNumber;
    }

    public ItemStack getClickedItem() {
        return clickedItem;
    }

    public ClickType getClickType() {
        return mode;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        windowId = buf.readByte();
        slotId = buf.readShort();
        packedClickData = buf.readByte();
        actionNumber = buf.readShort();
        mode = buf.readEnumValue(ClickType.class);
        clickedItem = buf.readItemStack();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeByte(windowId);
        buf.writeShort(slotId);
        buf.writeByte(packedClickData);
        buf.writeShort(actionNumber);
        buf.writeEnumValue(mode);
        buf.writeItemStack(clickedItem);
    }

    @Override
    public void processPacket(INetHandlerPlayServer handler) {
        handler.processClickWindow(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        if (mode == null) return null;
        // 1.12.2 sent the clicked stack for the server to compare; the modern packet carries what the client thinks changed and holds. With no
        // changed slots and the current cursor the server corrects whatever the click did
        return new net.minecraft.network.protocol.game.ServerboundContainerClickPacket(windowId, org.kylebeep.legacyconnector.v1_12_2.bridge.PacketCodec1122.containerState(windowId), slotId, packedClickData, mode.mcc$modern(),
                org.kylebeep.legacyconnector.v1_12_2.bridge.PacketCodec1122.cursor(windowId), new it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap<>());
    }
}
