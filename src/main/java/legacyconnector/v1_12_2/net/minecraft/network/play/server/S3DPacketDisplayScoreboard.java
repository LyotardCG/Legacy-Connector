package legacyconnector.v1_12_2.net.minecraft.network.play.server;

import legacyconnector.v1_12_2.net.minecraft.scoreboard.ScoreObjective;

/** 1.8's name of {@link SPacketDisplayObjective}. */
public class S3DPacketDisplayScoreboard extends SPacketDisplayObjective {
    public S3DPacketDisplayScoreboard() {
    }

    public S3DPacketDisplayScoreboard(int position, ScoreObjective objective) {
        super(position, objective);
    }
}
