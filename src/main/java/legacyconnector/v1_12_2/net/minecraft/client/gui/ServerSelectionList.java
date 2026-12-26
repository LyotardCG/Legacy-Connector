package legacyconnector.v1_12_2.net.minecraft.client.gui;

import java.util.ArrayList;
import java.util.List;

import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerList;
import legacyconnector.v1_12_2.net.minecraft.client.network.LanServerInfo;

/** The rows of the server list: the saved servers, the "scanning" row, the worlds found on the local network. */
public class ServerSelectionList extends GuiListExtended {
    private final GuiMultiplayer owner;
    private final List<ServerListEntryNormal> serverListInternet = new ArrayList<>();
    private final List<ServerListEntryLanDetected> serverListLan = new ArrayList<>();
    private final IGuiListEntry lanScanEntry = new ServerListEntryLanScan();
    private int selectedSlotIndex = -1;

    public ServerSelectionList(GuiMultiplayer ownerIn, Minecraft mcIn, int widthIn, int heightIn, int topIn, int bottomIn, int slotHeightIn) {
        super(mcIn, widthIn, heightIn, topIn, bottomIn, slotHeightIn);
        this.owner = ownerIn;
    }

    @Override
    public IGuiListEntry getListEntry(int index) {
        if (index < serverListInternet.size()) return serverListInternet.get(index);
        int rest = index - serverListInternet.size();
        return rest == 0 ? lanScanEntry : serverListLan.get(rest - 1);
    }

    @Override
    protected int getSize() {
        return serverListInternet.size() + 1 + serverListLan.size();
    }

    public void setSelectedSlotIndex(int selectedSlotIndexIn) {
        this.selectedSlotIndex = selectedSlotIndexIn;
    }

    @Override
    protected boolean isSelected(int slotIndex) {
        return slotIndex == selectedSlotIndex;
    }

    /** The selected row, -1 for none. */
    public int getSelected() {
        return selectedSlotIndex;
    }

    public void updateOnlineServers(ServerList servers) {
        serverListInternet.clear();
        for (int i = 0; i < servers.countServers(); i++) serverListInternet.add(new ServerListEntryNormal(owner, servers.getServerData(i)));
    }

    public void updateNetworkServers(List<LanServerInfo> found) {
        serverListLan.clear();
        for (LanServerInfo info : found) serverListLan.add(new ServerListEntryLanDetected(owner, info));
    }

    @Override
    protected int getScrollBarX() {
        return super.getScrollBarX() + 30;
    }

    @Override
    public int getListWidth() {
        return super.getListWidth() + 85;
    }
}
