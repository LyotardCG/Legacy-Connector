package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetObjectivePacket;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A 1.20.1 mod tracking an objective again: the start packets without the add the client cannot take twice. */
class LegacyScoreboard1201Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void onlyTheAddIsLeftOut() {
        Objective objective = new Scoreboard().addObjective("test.Level", ObjectiveCriteria.DUMMY, Component.literal("Level"),
                ObjectiveCriteria.RenderType.INTEGER, false, null);
        Packet<?> add = new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_ADD);
        Packet<?> change = new ClientboundSetObjectivePacket(objective, ClientboundSetObjectivePacket.METHOD_CHANGE);
        Packet<?> display = new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, objective);

        List<Packet<?>> kept = LegacyScoreboard1201.withoutAdd(List.of(add, display, change));
        assertEquals(2, kept.size());
        assertSame(display, kept.get(0));
        assertSame(change, kept.get(1));
    }
}
