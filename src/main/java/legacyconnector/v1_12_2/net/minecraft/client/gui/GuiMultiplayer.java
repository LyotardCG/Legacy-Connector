package legacyconnector.v1_12_2.net.minecraft.client.gui;

/**
 * The server list. Displaying it shows the modern server list with the open screen as its parent; a mod's subclass is a legacy screen, which
 * this class then is in full: the list with its LAN search, the buttons and what they do.
 */
public class GuiMultiplayer extends GuiScreen implements MccParented {
    private final GuiScreen parentScreen;
    /** True while the add-server screen opened from this list is showing. */
    public boolean addingServer;
    /** Phantom: the entry selected in the game's server list (when it is open). */
    @Deprecated
    public legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData selectedServer;
    /** Null until a hosted subclass is set up (or sets a list of its own, mods do by reflection). */
    private ServerSelectionList serverListSelector;
    private legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerList savedServerList;
    private GuiButton btnEditServer;
    private GuiButton btnSelectServer;
    private GuiButton btnDeleteServer;
    private boolean deletingServer;
    private boolean editingServer;
    private boolean directConnect;
    private String hoveringText;
    private legacyconnector.v1_12_2.net.minecraft.client.network.LanServerDetector.LanServerList lanServerList;
    private legacyconnector.v1_12_2.net.minecraft.client.network.LanServerDetector.ThreadLanServerFind lanServerDetector;
    private boolean initialized;
    /** What {@link #selectedServer} holds in a hosted list: the entry being added, edited or connected to. */
    private legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData mcc$entry;
    private final legacyconnector.v1_12_2.net.minecraft.client.network.ServerPinger oldServerPinger =
            new legacyconnector.v1_12_2.net.minecraft.client.network.ServerPinger();

    public GuiMultiplayer(GuiScreen parentScreen) {
        this.parentScreen = parentScreen;
    }

    /** The saved servers (read from servers.dat when first asked). */
    public legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerList getServerList() {
        if (savedServerList == null) savedServerList = new legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerList(mc);
        return savedServerList;
    }

    public legacyconnector.v1_12_2.net.minecraft.client.network.ServerPinger getOldServerPinger() {
        return oldServerPinger;
    }

    public static legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData mcc$get$selectedServer(GuiMultiplayer g) {
        if (g.mcc$hosted()) return g.mcc$entry;
        var data = mcc$selectedModern();
        return data == null ? null : legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData.mcc$of(data);
    }

    private static net.minecraft.client.multiplayer.ServerData mcc$selectedModern() {
        if (!(net.minecraft.client.Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen screen)) return null;
        try {
            var f = net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen.class.getDeclaredField("serverSelectionList");
            f.setAccessible(true);
            var list = (net.minecraft.client.gui.screens.multiplayer.ServerSelectionList) f.get(screen);
            return list.getSelected() instanceof net.minecraft.client.gui.screens.multiplayer.ServerSelectionList.OnlineServerEntry e ? e.getServerData() : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** This object draws the list itself; otherwise the game's own screen does. */
    boolean mcc$hosted() {
        return serverListSelector != null;
    }

    /** The quoted name stood in front of the text; the modern text has the place for it in itself. */
    private static String deleteWarning(String name) {
        String pattern = text("selectServer.deleteWarning");
        return pattern.contains("%") ? legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format("selectServer.deleteWarning", name)
                : "'" + name + "' " + pattern;
    }

    private static String text(String key) {
        return legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format(key);
    }

    @Override
    public void initGui() {
        legacyconnector.v1_12_2.org.lwjgl.input.Keyboard.enableRepeatEvents(true);
        buttonList.clear();
        if (initialized) {
            serverListSelector.setDimensions(width, height, 32, height - 64);
        } else {
            initialized = true;
            savedServerList = new legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerList(mc);
            lanServerList = new legacyconnector.v1_12_2.net.minecraft.client.network.LanServerDetector.LanServerList();
            try {
                lanServerDetector = new legacyconnector.v1_12_2.net.minecraft.client.network.LanServerDetector.ThreadLanServerFind(lanServerList);
                lanServerDetector.start();
            } catch (Exception e) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/Client").warn("Unable to start LAN server detection: {}", e.getMessage());
            }
            serverListSelector = new ServerSelectionList(this, mc, width, height, 32, height - 64, 36);
            serverListSelector.updateOnlineServers(savedServerList);
        }
        createButtons();
    }

    @Override
    public void handleMouseInput() throws java.io.IOException {
        super.handleMouseInput();
        if (serverListSelector != null) serverListSelector.handleMouseInput();
    }

    public void createButtons() {
        btnEditServer = addButton(new GuiButton(7, width / 2 - 154, height - 28, 70, 20, text("selectServer.edit")));
        btnDeleteServer = addButton(new GuiButton(2, width / 2 - 74, height - 28, 70, 20, text("selectServer.delete")));
        btnSelectServer = addButton(new GuiButton(1, width / 2 - 154, height - 52, 100, 20, text("selectServer.select")));
        buttonList.add(new GuiButton(4, width / 2 - 50, height - 52, 100, 20, text("selectServer.direct")));
        buttonList.add(new GuiButton(3, width / 2 + 4 + 50, height - 52, 100, 20, text("selectServer.add")));
        buttonList.add(new GuiButton(8, width / 2 + 4, height - 28, 70, 20, text("selectServer.refresh")));
        buttonList.add(new GuiButton(0, width / 2 + 4 + 76, height - 28, 75, 20, text("gui.cancel")));
        if (serverListSelector != null) selectServer(serverListSelector.getSelected());
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (lanServerList != null && serverListSelector != null && lanServerList.getWasUpdated()) {
            var found = lanServerList.getLanServers();
            lanServerList.setWasNotUpdated();
            serverListSelector.updateNetworkServers(found);
        }
        oldServerPinger.pingPendingNetworks();
    }

    @Override
    public void onGuiClosed() {
        legacyconnector.v1_12_2.org.lwjgl.input.Keyboard.enableRepeatEvents(false);
        if (lanServerDetector != null) {
            lanServerDetector.interrupt();
            lanServerDetector = null;
        }
        oldServerPinger.clearPendingNetworks();
    }

    private GuiListExtended.IGuiListEntry selectedEntry() {
        return serverListSelector == null || serverListSelector.getSelected() < 0 ? null : serverListSelector.getListEntry(serverListSelector.getSelected());
    }

    @Override
    protected void actionPerformed(GuiButton button) throws java.io.IOException {
        if (!button.enabled) return;
        var entry = selectedEntry();
        switch (button.id) {
            case 2 -> {
                if (entry instanceof ServerListEntryNormal normal && normal.getServerData().serverName != null) {
                    deletingServer = true;
                    mc.displayGuiScreen(new GuiYesNo(this, text("selectServer.deleteQuestion"),
                            deleteWarning(normal.getServerData().serverName), text("selectServer.deleteButton"),
                            text("gui.cancel"), serverListSelector.getSelected()));
                }
            }
            case 1 -> connectToSelected();
            case 4 -> {
                directConnect = true;
                mcc$entry = new legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData(text("selectServer.defaultName"), "", false);
                mc.displayGuiScreen(new GuiScreenServerList(this, mcc$entry));
            }
            case 3 -> {
                addingServer = true;
                mcc$entry = new legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData(text("selectServer.defaultName"), "", false);
                mc.displayGuiScreen(new GuiScreenAddServer(this, mcc$entry));
            }
            case 7 -> {
                if (entry instanceof ServerListEntryNormal normal) {
                    editingServer = true;
                    var data = normal.getServerData();
                    mcc$entry = new legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData(data.serverName, data.serverIP, false);
                    mcc$entry.copyFrom(data);
                    mc.displayGuiScreen(new GuiScreenAddServer(this, mcc$entry));
                }
            }
            case 0 -> mc.displayGuiScreen(parentScreen);
            case 8 -> refreshServerList();
            default -> { }
        }
    }

    private void refreshServerList() {
        mc.displayGuiScreen(new GuiMultiplayer(parentScreen));
    }

    @Override
    public void confirmClicked(boolean result, int id) {
        if (serverListSelector == null) {
            super.confirmClicked(result, id);
            return;
        }
        if (deletingServer) {
            deletingServer = false;
            if (result && selectedEntry() instanceof ServerListEntryNormal) {
                savedServerList.removeServerData(serverListSelector.getSelected());
                savedServerList.saveServerList();
                serverListSelector.setSelectedSlotIndex(-1);
                serverListSelector.updateOnlineServers(savedServerList);
            }
            mc.displayGuiScreen(this);
        } else if (directConnect) {
            directConnect = false;
            if (result) {
                connectToServer(mcc$entry);
            } else {
                mc.displayGuiScreen(this);
            }
        } else if (addingServer) {
            addingServer = false;
            if (result) {
                savedServerList.addServerData(mcc$entry);
                savedServerList.saveServerList();
                serverListSelector.setSelectedSlotIndex(-1);
                serverListSelector.updateOnlineServers(savedServerList);
            }
            mc.displayGuiScreen(this);
        } else if (editingServer) {
            editingServer = false;
            if (result && selectedEntry() instanceof ServerListEntryNormal normal) {
                var data = normal.getServerData();
                data.serverName = mcc$entry.serverName;
                data.serverIP = mcc$entry.serverIP;
                data.copyFrom(mcc$entry);
                savedServerList.saveServerList();
                serverListSelector.updateOnlineServers(savedServerList);
            }
            mc.displayGuiScreen(this);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws java.io.IOException {
        int selected = serverListSelector == null ? -1 : serverListSelector.getSelected();
        if (keyCode == 63) { // F5
            refreshServerList();
        } else if (selected < 0) {
            super.keyTyped(typedChar, keyCode);
        } else if (keyCode == 200) {
            moveSelection(selected, -1);
        } else if (keyCode == 208) {
            moveSelection(selected, 1);
        } else if (keyCode == 28 || keyCode == 156) {
            actionPerformed(buttonList.get(2));
        } else {
            super.keyTyped(typedChar, keyCode);
        }
    }

    /**
     * The arrow keys: the next row, or with shift the server itself. Past an end nothing is selected. From the "scanning" row the up arrow goes to the last row
     * of the list, as in the original. The down arrow goes on to the first LAN server: the original asked for a row behind the end there and crashed.
     */
    private void moveSelection(int selected, int step) {
        int last = step < 0 ? 0 : serverListSelector.getSize() - 1;
        if (isShiftKeyDown()) {
            boolean movable = step < 0 ? selected > 0 : selected < savedServerList.countServers() - 1;
            if (movable && serverListSelector.getListEntry(selected) instanceof ServerListEntryNormal) {
                savedServerList.swapServers(selected, selected + step);
                selectServer(selected + step);
                serverListSelector.scrollBy(step * serverListSelector.getSlotHeight());
                serverListSelector.updateOnlineServers(savedServerList);
            }
            return;
        }
        if (step < 0 ? selected <= last : selected >= last) {
            selectServer(-1);
            return;
        }
        selectServer(selected + step);
        serverListSelector.scrollBy(step * serverListSelector.getSlotHeight());
        int now = serverListSelector.getSelected();
        if (now >= 0 && serverListSelector.getListEntry(now) instanceof ServerListEntryLanScan) {
            if (step < 0 ? now > 0 : now < last) {
                selectServer(step < 0 ? serverListSelector.getSize() - 1 : now + 1);
                serverListSelector.scrollBy(step * serverListSelector.getSlotHeight());
            } else {
                selectServer(-1);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        hoveringText = null;
        drawDefaultBackground();
        if (serverListSelector != null) serverListSelector.drawScreen(mouseX, mouseY, partialTicks);
        drawCenteredString(fontRenderer, text("multiplayer.title"), width / 2, 20, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (hoveringText != null) drawHoveringText(java.util.List.of(hoveringText.split("\n", -1)), mouseX, mouseY);
    }

    /** A tooltip for this frame (the rows set it while they are drawn). */
    public void setHoveringText(String text) {
        this.hoveringText = text;
    }

    /** Selects a row (-1: none) and enables the buttons that go with it. */
    public void selectServer(int index) {
        if (serverListSelector == null) return;
        serverListSelector.setSelectedSlotIndex(index);
        var entry = index < 0 ? null : serverListSelector.getListEntry(index);
        // the buttons are missing while a mod's createButtons() leaves them out
        if (btnSelectServer != null) btnSelectServer.enabled = entry != null && !(entry instanceof ServerListEntryLanScan);
        if (btnEditServer != null) btnEditServer.enabled = entry instanceof ServerListEntryNormal;
        if (btnDeleteServer != null) btnDeleteServer.enabled = entry instanceof ServerListEntryNormal;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws java.io.IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (serverListSelector != null) serverListSelector.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        super.mouseReleased(mouseX, mouseY, state);
        if (serverListSelector != null) serverListSelector.mouseReleased(mouseX, mouseY, state);
    }

    public boolean canMoveUp(ServerListEntryNormal entry, int index) {
        return index > 0;
    }

    public boolean canMoveDown(ServerListEntryNormal entry, int index) {
        return index < getServerList().countServers() - 1;
    }

    public void moveServerUp(ServerListEntryNormal entry, int index, boolean toTheTop) {
        moveServer(index, toTheTop ? 0 : index - 1);
    }

    public void moveServerDown(ServerListEntryNormal entry, int index, boolean toTheEnd) {
        moveServer(index, toTheEnd ? getServerList().countServers() - 1 : index + 1);
    }

    private void moveServer(int from, int to) {
        getServerList().swapServers(from, to);
        if (serverListSelector == null) return;
        if (serverListSelector.getSelected() == from) selectServer(to);
        serverListSelector.updateOnlineServers(savedServerList);
    }

    /** Joins the selected server. */
    public void connectToSelected() {
        if (mcc$hosted()) {
            var entry = selectedEntry();
            if (entry instanceof ServerListEntryNormal normal) {
                connectToServer(normal.getServerData());
            } else if (entry instanceof ServerListEntryLanDetected lan) {
                var info = lan.getServerData();
                connectToServer(new legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData(info.getServerMotd(), info.getServerIpPort(), true));
            }
            return;
        }
        var data = mcc$get$selectedServer(this);
        if (data != null) org.kylebeep.legacyconnector.v1_12_2.client.Minecraft1122.connect(this, data.serverIP, data);
    }

    public void connectToServer(legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData server) {
        if (server != null) org.kylebeep.legacyconnector.v1_12_2.client.Minecraft1122.connect(this, server.serverIP, server);
    }

    @Override
    public GuiScreen mcc$parent() {
        return parentScreen;
    }
}
