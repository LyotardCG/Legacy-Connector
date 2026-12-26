package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.Score;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.ScoreObjective;

/** A score changes, or a name loses its score of one objective (of all when the objective is empty). */
public class SPacketUpdateScore implements Packet<INetHandlerPlayClient> {
    private String name = "";
    private String objective = "";
    private int value;
    private Action action;

    public SPacketUpdateScore() {
    }

    public SPacketUpdateScore(Score scoreIn) {
        name = scoreIn.getPlayerName();
        objective = scoreIn.getObjective().getName();
        value = scoreIn.getScorePoints();
        action = Action.CHANGE;
    }

    public SPacketUpdateScore(String nameIn) {
        name = nameIn;
        action = Action.REMOVE;
    }

    public SPacketUpdateScore(String nameIn, ScoreObjective objectiveIn) {
        name = nameIn;
        objective = objectiveIn.getName();
        action = Action.REMOVE;
    }

    public String getPlayerName() {
        return name;
    }

    public String getObjectiveName() {
        return objective;
    }

    public int getScoreValue() {
        return value;
    }

    public Action getScoreAction() {
        return action;
    }

    public enum Action {
        CHANGE, REMOVE
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        name = buf.readString(40);
        action = buf.readEnumValue(Action.class);
        objective = buf.readString(16);
        if (action != Action.REMOVE) value = buf.readVarInt();
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeString(name);
        buf.writeEnumValue(action);
        buf.writeString(objective);
        if (action != Action.REMOVE) buf.writeVarInt(value);
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleUpdateScore(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        if (action == null) return null;
        if (action == Action.REMOVE) return new net.minecraft.network.protocol.game.ClientboundSetScorePacket(net.minecraft.server.ServerScoreboard.Method.REMOVE, objective == null || objective.isEmpty() ? null : objective, name, 0);
        return new net.minecraft.network.protocol.game.ClientboundSetScorePacket(net.minecraft.server.ServerScoreboard.Method.CHANGE, objective, name, value);
    }
}
