package legacyconnector.v1_12_2.com.mojang.realmsclient.dto;

import java.util.ArrayList;
import java.util.List;

/** The Realms a player owns or was invited to. */
public class RealmsServerList extends ValueObject {
    public List<RealmsServer> servers;

    public static RealmsServerList mcc$of(com.mojang.realmsclient.dto.RealmsServerList modern) {
        RealmsServerList list = new RealmsServerList();
        list.servers = new ArrayList<>();
        for (var server : modern.servers) list.servers.add(RealmsServer.mcc$of(server));
        return list;
    }

    public static RealmsServerList parse(String json) {
        return mcc$of(com.mojang.realmsclient.dto.RealmsServerList.parse(json));
    }
}
