package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.ScorePlayerTeam;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.Team;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextFormatting;

/** A scoreboard team: 0 creates it, 1 removes it, 2 changes it, 3 adds players, 4 removes players. */
public class SPacketTeams implements Packet<INetHandlerPlayClient> {
    private String name = "";
    private String displayName = "";
    private String prefix = "";
    private String suffix = "";
    private String nameTagVisibility = Team.EnumVisible.ALWAYS.internalName;
    private String collisionRule = Team.CollisionRule.ALWAYS.name;
    private int color = -1;
    private final Collection<String> players = new ArrayList<>();
    private int action;
    private int friendlyFlags;

    public SPacketTeams() {
    }

    public SPacketTeams(ScorePlayerTeam teamIn, int actionIn) {
        name = teamIn.getName();
        action = actionIn;
        if (mcc$hasSettings()) {
            displayName = teamIn.getDisplayName();
            prefix = teamIn.getPrefix();
            suffix = teamIn.getSuffix();
            friendlyFlags = teamIn.getFriendlyFlags();
            nameTagVisibility = teamIn.getNameTagVisibility().internalName;
            collisionRule = teamIn.getCollisionRule().name;
            color = teamIn.getColor().getColorIndex();
        }
        if (action == 0) players.addAll(teamIn.getMembershipCollection());
    }

    public SPacketTeams(ScorePlayerTeam teamIn, Collection<String> playersIn, int actionIn) {
        if (actionIn != 3 && actionIn != 4) throw new IllegalArgumentException("Method must be join or leave for player constructor");
        if (playersIn == null || playersIn.isEmpty()) throw new IllegalArgumentException("Players cannot be null/empty");
        action = actionIn;
        name = teamIn.getName();
        players.addAll(playersIn);
    }

    private boolean mcc$hasSettings() {
        return action == 0 || action == 2;
    }

    private boolean mcc$hasPlayers() {
        return action == 0 || action == 3 || action == 4;
    }

    public String getName() {
        return name;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getPrefix() {
        return prefix;
    }

    public String getSuffix() {
        return suffix;
    }

    public Collection<String> getPlayers() {
        return players;
    }

    public int getAction() {
        return action;
    }

    public int getFriendlyFlags() {
        return friendlyFlags;
    }

    public int getColor() {
        return color;
    }

    public String getNameTagVisibility() {
        return nameTagVisibility;
    }

    public String getCollisionRule() {
        return collisionRule;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        name = buf.readString(16);
        action = buf.readByte();
        if (mcc$hasSettings()) {
            displayName = buf.readString(32);
            prefix = buf.readString(16);
            suffix = buf.readString(16);
            friendlyFlags = buf.readByte();
            nameTagVisibility = buf.readString(32);
            collisionRule = buf.readString(32);
            color = buf.readByte();
        }
        if (mcc$hasPlayers()) {
            int count = buf.readVarInt();
            for (int i = 0; i < count; i++) players.add(buf.readString(40));
        }
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeString(name);
        buf.writeByte(action);
        if (mcc$hasSettings()) {
            buf.writeString(displayName);
            buf.writeString(prefix);
            buf.writeString(suffix);
            buf.writeByte(friendlyFlags);
            buf.writeString(nameTagVisibility);
            buf.writeString(collisionRule);
            buf.writeByte(color);
        }
        if (mcc$hasPlayers()) {
            buf.writeVarInt(players.size());
            for (String player : players) buf.writeString(player);
        }
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleTeams(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        if (mcc$hasPlayers() && action != 0) {
            // the modern packet has a constructor for one player only
            return org.kylebeep.legacyconnector.v1_12_2.bridge.PacketCodec1122.read(net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.STREAM_CODEC, b -> {
                b.writeUtf(name);
                b.writeByte(action);
                b.writeCollection(players, net.minecraft.network.FriendlyByteBuf::writeUtf);
            });
        }
        // a team of a scoreboard of its own: the packet reads everything off it
        var team = new net.minecraft.world.scores.PlayerTeam(new net.minecraft.world.scores.Scoreboard(), name);
        if (!mcc$hasSettings()) return net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.createRemovePacket(team);
        var legacy = new ScorePlayerTeam(team);
        legacy.setDisplayName(displayName);
        legacy.setPrefix(prefix);
        legacy.setSuffix(suffix);
        legacy.setColor(TextFormatting.fromColorIndex(color));
        legacy.setFriendlyFlags(friendlyFlags);
        legacy.setNameTagVisibility(Team.EnumVisible.getByName(nameTagVisibility));
        legacy.setCollisionRule(Team.CollisionRule.getByName(collisionRule));
        team.getPlayers().addAll(players);
        return net.minecraft.network.protocol.game.ClientboundSetPlayerTeamPacket.createAddOrModifyPacket(team, action == 0);
    }
}
