package org.kylebeep.legacyconnector.v1_6_4.bridge;

import java.util.LinkedHashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.client.gui.GuiScreen;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.InventoryPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.IInventory;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import org.kylebeep.legacyconnector.v1_7_10.bridge.EntityBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.GuiBridge;
import org.kylebeep.legacyconnector.v1_7_10.gui.LegacyMenu;

/**
 * GUIs of mods for Minecraft 1.2.5 and older in single player. A right click built the GUI on the spot from the player, the stack and the tile entity of the one
 * world and showed it ({@code ModLoader.openGUI(player, new GuiX(player.inventory, tile))}). Here that code runs on the integrated server, whose player is not the
 * client's. A GUI without slots is shown as it is: it holds the server's objects, so what it writes is written where it counts. The container of a GUI with slots
 * is opened by the server like any other, and the client shows the mod's GUI over stand-in slots that the server fills ({@link Mirror}).
 */
public final class SingleWorldGuis {
    private SingleWorldGuis() {}

    /** The mod id of an open-menu message that names a GUI kept here. */
    public static final String STAGED = "legacyconnector:single_world";

    /** GUIs built on the server's thread, until the client opens the menu; a message that never arrives does not keep its GUI for ever. */
    private static final Map<Integer, GuiContainer> WAITING = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Integer, GuiContainer> eldest) {
            return size() > 8;
        }
    };
    private static int next;

    /** The server's object of the player at this computer; null outside single player. */
    static ServerPlayer localServerPlayer() {
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        var local = mc.player;
        return server == null || local == null ? null : server.getPlayerList().getPlayer(local.getUUID());
    }

    /** Whether {@code player} is the server's object of the player at this computer and a single-world mod asks. */
    public static boolean isLocal(EntityPlayer player, GuiScreen gui) {
        return player != null && player.mcc$entity instanceof ServerPlayer sp && asks(gui) && sp == localServerPlayer();
    }

    private static boolean asks(GuiScreen gui) {
        return Mc125Host.active() && (Mc125Host.singleWorld(gui) || Mc125Host.singleWorldCaller());
    }

    /** A legacy GUI is to be shown: true when that is dealt with here. */
    public static boolean takes(GuiScreen gui) {
        if (gui == null || !Mc125Host.active()) return false;
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        if (server == null) return false;
        if (SingleWorldUse.onClient()) return true; // the server's run of the same click opens it
        // the player's own inventory screen is the game's
        if (!(gui instanceof GuiContainer screen) || screen.inventorySlots == null || screen.inventorySlots.inventorySlots.isEmpty()
                || gui.getClass().getSimpleName().equals("GuiInventory") || !asks(gui)) return false;
        ServerPlayer player = localServerPlayer();
        if (player == null) return false;
        if (server.isSameThread()) {
            open(player, screen);
        } else {
            // built on the client (a key, another GUI): its slots were made over the client's copies
            server.execute(() -> {
                toServer(screen.inventorySlots, player);
                open(player, screen);
            });
        }
        return true;
    }

    private static void open(ServerPlayer player, GuiContainer gui) {
        int id;
        synchronized (WAITING) {
            id = next++;
            WAITING.put(id, gui);
        }
        GuiBridge.openContainer(player, gui.inventorySlots, STAGED, id, 0, 0, 0);
    }

    /** The client's menu of a GUI kept here. */
    public static LegacyMenu clientMenu(int windowId, Inventory inv, int id) {
        GuiContainer gui;
        synchronized (WAITING) {
            gui = WAITING.remove(id);
        }
        return new LegacyMenu(GuiBridge.menuType(), windowId, inv, new Mirror(gui == null ? null : gui.inventorySlots), gui);
    }

    /** Slots over the client's player inventory or a tile entity of the client world show the server's instead. */
    static void toServer(Container container, ServerPlayer player) {
        InventoryPlayer mine = ((EntityPlayer) EntityBridge.wrap(player)).inventory;
        World world = World.mcc$wrap(player.level());
        for (Object o : container.inventorySlots) {
            Slot slot = (Slot) o;
            IInventory was = slot.inventory;
            if (was instanceof InventoryPlayer p && p.player != null && p.player.mcc$entity != null && p.player.mcc$entity.level().isClientSide()) {
                slot.inventory = mine;
            } else if (was instanceof TileEntity tile && tile.getWorldObj() != null && tile.getWorldObj() != world) {
                TileEntity real = world.getTileEntity(tile.xCoord, tile.yCoord, tile.zCoord);
                if (real != null && real.getClass() == tile.getClass()) slot.inventory = (IInventory) real;
            }
        }
    }

    /**
     * The client's side of such a container: one stand-in slot per slot, with the stack the server sent last. The mod's own container belongs to the server's thread;
     * a click guessed on the client would move its stacks a second time.
     */
    static final class Mirror extends Container {
        Mirror(Container of) {
            if (of != null) for (Object o : of.inventorySlots) addSlotToContainer(new MirrorSlot((Slot) o));
        }

        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return true;
        }

        @Override
        public ItemStack transferStackInSlot(EntityPlayer player, int slot) {
            return null; // the server answers a shift-click
        }
    }

    /** One slot of a {@link Mirror}. */
    public static final class MirrorSlot extends Slot {
        private final Slot of;
        private ItemStack stack;

        MirrorSlot(Slot of) {
            super(of.inventory, of.getSlotIndex(), of.xDisplayPosition, of.yDisplayPosition);
            this.of = of;
        }

        /** The mod moved its slot (scrolling lists, tabs). */
        public void follow() {
            xDisplayPosition = of.xDisplayPosition;
            yDisplayPosition = of.yDisplayPosition;
        }

        @Override
        public ItemStack getStack() {
            return stack;
        }

        @Override
        public void putStack(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public ItemStack decrStackSize(int amount) {
            if (stack == null || amount < stack.mcc$count()) return stack == null ? null : stack.splitStack(amount);
            ItemStack all = stack;
            stack = null;
            return all;
        }

        @Override
        public void onSlotChanged() {}

        @Override
        public void onPickupFromSlot(EntityPlayer player, ItemStack taken) {}

        @Override
        public boolean isItemValid(ItemStack stack) {
            return of.isItemValid(stack);
        }

        @Override
        public int getSlotStackLimit() {
            return of.getSlotStackLimit();
        }

        @Override
        public boolean canTakeStack(EntityPlayer player) {
            return of.canTakeStack(player);
        }

        @Override
        public boolean canBeHovered() {
            return of.canBeHovered();
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.IIcon getBackgroundIconIndex() {
            return of.getBackgroundIconIndex();
        }

        @Override
        public legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation getBackgroundIconTexture() {
            return of.getBackgroundIconTexture();
        }
    }
}
