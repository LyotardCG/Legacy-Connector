package legacyconnector.v1_12_2.com.mojang.realmsclient.dto;

/** A player invited to a Realm. */
public class PlayerInfo {
    private String name;
    private String uuid;
    private boolean operator;
    private boolean accepted;
    private boolean online;

    static PlayerInfo mcc$of(com.mojang.realmsclient.dto.PlayerInfo modern) {
        PlayerInfo info = new PlayerInfo();
        info.name = modern.getName();
        info.uuid = RealmsServer.mcc$id(modern.getUuid());
        info.operator = modern.isOperator();
        info.accepted = modern.getAccepted();
        info.online = modern.getOnline();
        return info;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUuid() {
        return uuid;
    }

    public void setUuid(String uuid) {
        this.uuid = uuid;
    }

    public boolean isOperator() {
        return operator;
    }

    public void setOperator(boolean operator) {
        this.operator = operator;
    }

    public boolean getAccepted() {
        return accepted;
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    public boolean getOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }
}
