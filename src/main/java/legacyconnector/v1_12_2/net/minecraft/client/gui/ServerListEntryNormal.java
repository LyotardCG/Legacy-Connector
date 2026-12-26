package legacyconnector.v1_12_2.net.minecraft.client.gui;

/**
 * A saved server in the server list: icon, name, MOTD, player count and connection (pinged when first drawn), double-click joins. "Another version"
 * is one that differs from the running game's, not from 1.12.2, which is what an entry says before its server has answered. Forge's mark of a modded server
 * beside the row (compatible or not, how many mods) is not drawn.
 */
public class ServerListEntryNormal implements GuiListExtended.IGuiListEntry {
    /** Asks the servers, five at a time, off the game's thread (finding an address can take seconds). */
    private static final java.util.concurrent.ThreadPoolExecutor EXECUTOR = new java.util.concurrent.ScheduledThreadPoolExecutor(5,
            new com.google.common.util.concurrent.ThreadFactoryBuilder().setNameFormat("Server Pinger #%d").setDaemon(true).build());
    private static final legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation SERVER_SELECTION_BUTTONS =
            new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("textures/gui/server_selection.png");
    private final GuiMultiplayer owner;
    private final legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData server;
    private long lastClickTime;
    private final org.kylebeep.legacyconnector.v1_12_2.client.ServerIcon1122 icon;
    private String shownIcon;

    protected ServerListEntryNormal(GuiMultiplayer owner, legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData serverIn) {
        this.owner = owner;
        this.server = serverIn;
        this.icon = new org.kylebeep.legacyconnector.v1_12_2.client.ServerIcon1122(serverIn.serverIP);
    }

    public legacyconnector.v1_12_2.net.minecraft.client.multiplayer.ServerData getServerData() {
        return server;
    }

    @Override
    public void drawEntry(int slotIndex, int x, int y, int listWidth, int slotHeight, int mouseX, int mouseY, boolean isSelected, float partialTicks) {
        if (!server.pinged) {
            server.pinged = true;
            server.pingToServer = -2L;
            server.serverMOTD = "";
            server.populationInfo = "";
            EXECUTOR.submit(() -> {
                try {
                    owner.getOldServerPinger().ping(server);
                } catch (java.net.UnknownHostException e) {
                    server.pingToServer = -1L;
                    server.serverMOTD = legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.DARK_RED + legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format("multiplayer.status.cannot_resolve");
                } catch (Exception e) {
                    server.pingToServer = -1L;
                    server.serverMOTD = legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.DARK_RED + legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format("multiplayer.status.cannot_connect");
                }
            });
        }
        var font = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().fontRenderer;
        if (font == null) return;
        font.drawString(server.serverName, x + 32 + 3, y + 1, 0xFFFFFF);
        if (server.serverMOTD != null) {
            var lines = font.listFormattedStringToWidth(server.serverMOTD, listWidth - 32 - 2);
            for (int i = 0; i < Math.min(lines.size(), 2); i++) font.drawString(lines.get(i), x + 32 + 3, y + 12 + font.FONT_HEIGHT * i, 0x808080);
        }
        int differs = mcc$versionDiffers(server.version, net.minecraft.SharedConstants.getProtocolVersion(), server.mcc$answered);
        String population = differs != 0 ? legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting.DARK_RED + server.gameVersion : server.populationInfo;
        int counted = population == null ? 0 : font.getStringWidth(population);
        if (counted > 0) font.drawString(population, x + listWidth - counted - 15 - 2, y + 1, 0x808080);
        int column = 0, bars;
        String connection, players = null;
        if (differs != 0) {
            bars = 5;
            connection = mcc$text(differs > 0 ? "multiplayer.status.client_out_of_date" : "multiplayer.status.server_out_of_date");
            players = server.playerList;
        } else if (server.pinged && server.pingToServer != -2L) {
            bars = mcc$bars(server.pingToServer);
            connection = server.pingToServer < 0L ? mcc$text("multiplayer.status.no_connection") : server.pingToServer + "ms";
            if (server.pingToServer >= 0L) players = server.playerList;
        } else {
            column = 1;
            bars = (int) (legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getSystemTime() / 100L + slotIndex * 2L & 7L);
            if (bars > 4) bars = 8 - bars;
            connection = mcc$text("multiplayer.status.pinging");
        }
        legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(Gui.ICONS);
        Gui.drawModalRectWithCustomSizedTexture(x + listWidth - 15, y, column * 10, 176 + bars * 8, 10, 8, 256.0F, 256.0F);
        String given = server.getBase64EncodedIconData();
        if (given != null && !given.equals(shownIcon)) {
            shownIcon = given;
            if (!icon.show(given, server.serverName, server.serverIP)) server.setBase64EncodedIconData(null);
            owner.getServerList().saveServerList();
        }
        drawTextureAt(x, y, icon.texture());
        int over = mouseX - x, down = mouseY - y;
        if (over >= listWidth - 15 && over <= listWidth - 5 && down >= 0 && down <= 8) {
            owner.setHoveringText(connection);
        } else if (over >= listWidth - counted - 15 - 2 && over <= listWidth - 15 - 2 && down >= 0 && down <= 8) {
            owner.setHoveringText(players);
        }
        // the join and move arrows over the icon of the row under the mouse (or of every row on a touch screen)
        if (isSelected || net.minecraft.client.Minecraft.getInstance().options.touchscreen().get()) {
            legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(SERVER_SELECTION_BUTTONS);
            Gui.drawRect(x, y, x + 32, y + 32, 0xA0909090);
            legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            arrow(x, y, 0, over > 16 && over < 32);
            if (owner.canMoveUp(this, slotIndex)) arrow(x, y, 96, over < 16 && down < 16);
            if (owner.canMoveDown(this, slotIndex)) arrow(x, y, 64, over < 16 && down > 16);
        }
    }

    protected void drawTextureAt(int x, int y, legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation texture) {
        legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager.enableBlend();
        Gui.drawModalRectWithCustomSizedTexture(x, y, 0.0F, 0.0F, 32, 32, 32.0F, 32.0F);
        legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager.disableBlend();
    }

    private static String mcc$text(String key) {
        return legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format(key);
    }

    /** Above 0 when the server is of a newer version, below when of an older one; 340 is also what an entry has before its server answers. */
    static int mcc$versionDiffers(int server, int game, boolean answered) {
        return server == 340 && !answered ? 0 : Integer.compare(server, game);
    }

    /** The row of the connection picture: 0 with all bars to 4 with one, 5 crossed out. */
    static int mcc$bars(long ping) {
        return ping < 0L ? 5 : ping < 150L ? 0 : ping < 300L ? 1 : ping < 600L ? 2 : ping < 1000L ? 3 : 4;
    }

    private static void arrow(int x, int y, float u, boolean hovered) {
        Gui.drawModalRectWithCustomSizedTexture(x, y, u, hovered ? 32.0F : 0.0F, 32, 32, 256.0F, 256.0F);
    }

    @Override
    public void updatePosition(int slotIndex, int x, int y, float partialTicks) {
    }

    @Override
    public boolean mousePressed(int slotIndex, int mouseX, int mouseY, int mouseEvent, int relativeX, int relativeY) {
        if (owner.mcc$hosted() && relativeX <= 32) {
            if (relativeX > 16 && relativeX < 32) {
                owner.selectServer(slotIndex);
                owner.connectToSelected();
                return true;
            }
            if (relativeX < 16 && relativeY < 16 && owner.canMoveUp(this, slotIndex)) {
                owner.moveServerUp(this, slotIndex, GuiScreen.isShiftKeyDown());
                return true;
            }
            if (relativeX < 16 && relativeY > 16 && owner.canMoveDown(this, slotIndex)) {
                owner.moveServerDown(this, slotIndex, GuiScreen.isShiftKeyDown());
                return true;
            }
        }
        owner.selectServer(slotIndex);
        long now = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getSystemTime();
        if (now - lastClickTime < 250L) {
            // a mod's entry in a list of its own: the owner has no rows to select from
            if (owner.mcc$hosted()) owner.connectToSelected();
            else owner.connectToServer(server);
        }
        lastClickTime = now;
        return false;
    }

    @Override
    public void mouseReleased(int slotIndex, int x, int y, int mouseEvent, int relativeX, int relativeY) {
    }
}
