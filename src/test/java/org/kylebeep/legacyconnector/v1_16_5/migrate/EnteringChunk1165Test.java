package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityEvent.EnteringSection;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 36 posted EnteringChunk for an entity put into the world too, not only for each change of its section. */
class EnteringChunk1165Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static List<String> listen(IEventBus bus) {
        List<String> seen = new ArrayList<>();
        bus.addListener((EnteringChunk1165 e) -> seen.add(e.getNewChunkX() + "," + e.getNewChunkZ() + " from " + e.getOldChunkX() + "," + e.getOldChunkZ()));
        return seen;
    }

    @Test
    void anEntityThatMovesOrIsPutIntoTheWorldEntersItsChunk() throws Exception {
        var bus = BusBuilder.builder().build();
        EnteringChunk1165.register(bus);
        var seen = listen(bus);
        var entity = Allocated.standingFor(null, new BlockPos(-1, 70, 33));
        bus.post(new EntityJoinLevelEvent(entity, null));
        bus.post(new EnteringSection(entity, SectionPos.asLong(-1, 4, 2), SectionPos.asLong(-2, 4, 3)));
        assertEquals(List.of("-1,2 from 0,0", "-2,3 from -1,2"), seen);
    }

    @Test
    void aRefusedEntityEntersNoChunk() throws Exception {
        var bus = BusBuilder.builder().build();
        bus.addListener((EntityJoinLevelEvent e) -> e.setCanceled(true));
        EnteringChunk1165.register(bus);
        var seen = listen(bus);
        bus.post(new EntityJoinLevelEvent(Allocated.standingFor(null, BlockPos.ZERO), null));
        assertEquals(List.of(), seen);
    }
}
