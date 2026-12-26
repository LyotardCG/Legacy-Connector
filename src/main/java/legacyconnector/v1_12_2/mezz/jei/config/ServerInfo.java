package legacyconnector.v1_12_2.mezz.jei.config;

/** What JEI 4 (1.12.2) knew about the server. */
public final class ServerInfo {
    private ServerInfo() {
    }

    /**
     * Whether the server takes JEI's packets. Mods ask before they send the transfer packet, and that packet is carried and answered by the
     * layer ({@code ProxyCommon.sendPacketToServer}): so it is the layer on the server that counts, not the modern JEI.
     */
    public static boolean isJeiOnServer() {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        var connection = minecraft == null ? null : minecraft.getConnection();
        return connection != null && org.kylebeep.legacyconnector.forge.compat.network.Payloads.present(connection.getConnection());
    }
}
