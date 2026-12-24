package legacyconnector.v1_12_2.net.minecraft.scoreboard;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.12 kept one ScorePlayerTeam per team, and mods compare teams with == (TF2 Stuff: getTeam(a) == getTeam(b) decides who is an ally). */
class TeamViews1122Test {
    @BeforeAll static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aTeamHasOneViewWhileAnythingHoldsIt() {
        var scoreboard = new Scoreboard(new net.minecraft.world.scores.Scoreboard());
        ScorePlayerTeam red = scoreboard.createTeam("RED");
        ScorePlayerTeam blu = scoreboard.createTeam("BLU");
        assertSame(red, scoreboard.getTeam("RED"));
        assertSame(red, ScorePlayerTeam.mcc$of(red.mcc$modern()));
        assertSame(blu, scoreboard.getTeam("BLU"));
        assertNotSame(red, blu);
    }
}
