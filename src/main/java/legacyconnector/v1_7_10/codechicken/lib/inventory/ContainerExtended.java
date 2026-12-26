package legacyconnector.v1_7_10.codechicken.lib.inventory;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.packet.PacketCustom;
import legacyconnector.v1_7_10.cpw.mods.fml.common.FMLCommonHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.ICrafting;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_7_10.net.minecraft.network.play.INetHandlerPlayServer;

/**
 * A container that listens to itself and passes the changes on to its players, so that a subclass can send stacks larger than a byte and packets of its
 * own. Both sides know an open container by a number the server sends when a player opens it.
 */
public abstract class ContainerExtended extends Container implements ICrafting {
    private static final String CHANNEL = "CCL:Container";
    /** The packet that carries the number itself. */
    private static final int NUMBER = 1;
    private static int lastID;

    public LinkedList<EntityPlayerMP> playerCrafters = new LinkedList<>();
    private int netID;

    static {
        PacketCustom.assignHandler(CHANNEL, new ServerHandler());
        if (FMLCommonHandler.instance().getSide() == Side.CLIENT) PacketCustom.assignHandler(CHANNEL, new ClientHandler());
    }

    public ContainerExtended() {
        crafters.add(this);
        if (FMLCommonHandler.instance().getEffectiveSide() == Side.SERVER) netID = ++lastID;
    }

    @Override
    public void addCraftingToCrafters(ICrafting crafter) {
        if (!(crafter instanceof EntityPlayerMP player)) {
            super.addCraftingToCrafters(crafter);
            return;
        }
        playerCrafters.add(player);
        new PacketCustom(CHANNEL, NUMBER).writeInt(netID).sendToPlayer(player);
        sendContainerAndContentsToPlayer(this, getInventory(), List.of(player));
        detectAndSendChanges();
    }

    @Override
    public void removeCraftingFromCrafters(ICrafting crafter) {
        if (crafter instanceof EntityPlayerMP) playerCrafters.remove(crafter);
        else super.removeCraftingFromCrafters(crafter);
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void sendContainerAndContentsToPlayer(Container container, List list) {
        sendContainerAndContentsToPlayer(container, (List<ItemStack>) list, playerCrafters);
    }

    public void sendContainerAndContentsToPlayer(Container container, List<ItemStack> list, List<EntityPlayerMP> players) {
        List<ItemStack> small = new ArrayList<>(list);
        small.replaceAll(s -> large(s) ? null : s);
        for (EntityPlayerMP player : players) player.sendContainerAndContentsToPlayer(container, small);
        for (int slot = 0; slot < list.size(); slot++) if (large(list.get(slot))) sendLargeStack(list.get(slot), slot, players);
    }

    private static boolean large(ItemStack stack) {
        return stack != null && ItemStack.mcc$get$stackSize(stack) > Byte.MAX_VALUE;
    }

    /** For subclasses with such stacks: vanilla's packet has one byte for the size. */
    public void sendLargeStack(ItemStack stack, int slot, List<EntityPlayerMP> players) {}

    @Override
    public void sendProgressBarUpdate(Container container, int id, int value) {
        for (EntityPlayerMP player : playerCrafters) player.sendProgressBarUpdate(container, id, value);
    }

    public void sendProgressBarUpdate(int id, int value) {
        for (Object crafter : crafters) ((ICrafting) crafter).sendProgressBarUpdate(this, id, value);
    }

    @Override
    public void sendSlotContents(Container container, int slot, ItemStack stack) {
        if (large(stack)) sendLargeStack(stack, slot, playerCrafters);
        else for (EntityPlayerMP player : playerCrafters) player.sendSlotContents(container, slot, stack);
    }

    @Override
    public ItemStack slotClick(int slot, int button, int modifier, EntityPlayer player) {
        if (slot >= 0 && slot < inventorySlots.size() && getSlot(slot) instanceof SlotHandleClicks own) return own.slotClick(this, player, button, modifier);
        return super.slotClick(slot, button, modifier, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = getSlot(index);
        if (slot == null || !slot.getHasStack()) return null;
        ItemStack stack = slot.getStack();
        ItemStack before = stack.copy();
        if (!doMergeStackAreas(index, stack)) return null;
        if (ItemStack.mcc$get$stackSize(stack) == 0) slot.putStack(null);
        else slot.onSlotChanged();
        return before;
    }

    /** Where a shift-clicked stack goes: subclasses call {@link #mergeItemStack} for the slots it may enter. */
    public boolean doMergeStackAreas(int slotIndex, ItemStack stack) {
        return false;
    }

    /** As vanilla's, but a slot's own limit and its rules for items count too. */
    @Override
    public boolean mergeItemStack(ItemStack stack, int startIndex, int endIndex, boolean reverse) {
        if (stack == null) return false;
        boolean merged = false;
        for (int pass = stack.isStackable() ? 0 : 1; pass < 2; pass++) {
            for (int n = startIndex; n < endIndex; n++) {
                int size = ItemStack.mcc$get$stackSize(stack);
                if (size <= 0) return merged;
                Slot slot = getSlot(reverse ? endIndex - 1 - (n - startIndex) : n);
                int limit = Math.min(stack.getMaxStackSize(), slot.getSlotStackLimit());
                ItemStack in = slot.getStack();
                if (pass == 0) {
                    if (in == null || !InventoryUtils.canStack(in, stack)) continue;
                    int moved = Math.min(size, limit - ItemStack.mcc$get$stackSize(in));
                    if (moved <= 0) continue;
                    ItemStack.mcc$set$stackSize(in, ItemStack.mcc$get$stackSize(in) + moved);
                    ItemStack.mcc$set$stackSize(stack, size - moved);
                } else {
                    if (in != null || !slot.isItemValid(stack)) continue;
                    slot.putStack(stack.splitStack(Math.min(size, limit)));
                }
                slot.onSlotChanged();
                merged = true;
            }
        }
        return merged;
    }

    protected void bindPlayerInventory(InventoryPlayer inventory) {
        bindPlayerInventory(inventory, 8, 84);
    }

    protected void bindPlayerInventory(InventoryPlayer inventory, int x, int y) {
        for (int i = 0; i < 27; i++) addSlotToContainer(new Slot(inventory, i + 9, x + i % 9 * 18, y + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(inventory, i, x + i * 18, y + 58));
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return true;
    }

    public void sendContainerPacket(PacketCustom packet) {
        for (EntityPlayerMP player : playerCrafters) packet.sendToPlayer(player);
    }

    /** A packet for the same container on the other side; type 1 is taken. */
    public PacketCustom getPacket(int type) {
        if (type == NUMBER) throw new IllegalArgumentException("Packet type 1 is reserved for network synchronisation in ContainerExtended");
        return new PacketCustom(CHANNEL, type).writeInt(netID);
    }

    public void handleClientPacket(PacketCustom packet) {}

    public void handleServerPacket(PacketCustom packet) {}

    private static final class ServerHandler implements PacketCustom.IServerPacketHandler {
        @Override
        public void handlePacket(PacketCustom packet, EntityPlayerMP sender, INetHandlerPlayServer handler) {
            if (EntityPlayer.mcc$get$openContainer(sender) instanceof ContainerExtended c && c.netID == packet.readInt()) c.handleServerPacket(packet);
        }
    }

    private static final class ClientHandler implements PacketCustom.IClientPacketHandler {
        @Override
        public void handlePacket(PacketCustom packet, Minecraft mc, INetHandlerPlayClient handler) {
            if (!(EntityPlayer.mcc$get$openContainer(Minecraft.mcc$get$thePlayer(mc)) instanceof ContainerExtended c)) return;
            if (packet.getType() == NUMBER) c.netID = packet.readInt();
            else if (c.netID == packet.readInt()) c.handleClientPacket(packet);
        }
    }
}
