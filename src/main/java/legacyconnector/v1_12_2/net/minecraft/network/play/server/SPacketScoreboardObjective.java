package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import java.io.IOException;
import legacyconnector.v1_12_2.net.minecraft.network.Packet;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.network.play.INetHandlerPlayClient;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.IScoreCriteria;
import legacyconnector.v1_12_2.net.minecraft.scoreboard.ScoreObjective;

/** A scoreboard objective: 0 creates it, 1 removes it, 2 changes its title. */
public class SPacketScoreboardObjective implements Packet<INetHandlerPlayClient> {
    private String objectiveName;
    private String objectiveValue;
    private IScoreCriteria.EnumRenderType type;
    private int action;

    public SPacketScoreboardObjective() {
    }

    public SPacketScoreboardObjective(ScoreObjective objective, int actionIn) {
        objectiveName = objective.getName();
        objectiveValue = objective.getDisplayName();
        type = objective.getCriteria().getRenderType();
        action = actionIn;
    }

    public String getObjectiveName() {
        return objectiveName;
    }

    public String getObjectiveValue() {
        return objectiveValue;
    }

    public int getAction() {
        return action;
    }

    public IScoreCriteria.EnumRenderType getRenderType() {
        return type;
    }

    @Override
    public void readPacketData(PacketBuffer buf) throws IOException {
        objectiveName = buf.readString(16);
        action = buf.readByte();
        if (action == 0 || action == 2) {
            objectiveValue = buf.readString(32);
            type = IScoreCriteria.EnumRenderType.getByName(buf.readString(16));
        }
    }

    @Override
    public void writePacketData(PacketBuffer buf) throws IOException {
        buf.writeString(objectiveName);
        buf.writeByte(action);
        if (action == 0 || action == 2) {
            buf.writeString(objectiveValue);
            buf.writeString(type.getRenderType());
        }
    }

    @Override
    public void processPacket(INetHandlerPlayClient handler) {
        handler.handleScoreboardObjective(this);
    }

    @Override
    public net.minecraft.network.protocol.Packet<?> mcc$modern() {
        if (objectiveName == null) return null;
        var title = net.minecraft.network.chat.Component.literal(objectiveValue == null ? "" : objectiveValue);
        var render = type == IScoreCriteria.EnumRenderType.HEARTS ? net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.HEARTS
                : net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.INTEGER;
        return new net.minecraft.network.protocol.game.ClientboundSetObjectivePacket(new net.minecraft.world.scores.Objective(new net.minecraft.world.scores.Scoreboard(), objectiveName,
                net.minecraft.world.scores.criteria.ObjectiveCriteria.DUMMY, title, render, false, null), action);
    }
}
