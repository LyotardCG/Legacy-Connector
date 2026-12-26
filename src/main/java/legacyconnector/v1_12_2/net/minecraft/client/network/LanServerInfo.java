package legacyconnector.v1_12_2.net.minecraft.client.network;

/** A world found on the local network. */
public class LanServerInfo {
    private final String lanServerMotd;
    private final String lanServerIpPort;
    private long timeLastSeen;

    public LanServerInfo(String motd, String address) {
        this.lanServerMotd = motd;
        this.lanServerIpPort = address;
        updateLastSeen();
    }

    public String getServerMotd() {
        return lanServerMotd;
    }

    public String getServerIpPort() {
        return lanServerIpPort;
    }

    public void updateLastSeen() {
        timeLastSeen = System.currentTimeMillis();
    }
}
