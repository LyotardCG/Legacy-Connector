package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.EntityEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.event.entity.EntityEvent.EnteringSection;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge posted EntityEvent.EnteringChunk for an entity put into the world and for each change of its section. */
class EnteringChunk1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    public static final class Listener {
        final List<String> seen = new ArrayList<>();
        final List<Object> entities = new ArrayList<>();

        @SubscribeEvent
        public void entering(EntityEvent.EnteringChunk e) {
            entities.add(e.entity);
            seen.add(e.newChunkX + "," + e.newChunkZ + " from " + e.oldChunkX + "," + e.oldChunkZ);
        }
    }

    private final Listener listener = new Listener();

    @BeforeEach
    void listen() {
        MinecraftForge.EVENT_BUS.register(listener);
    }

    @AfterEach
    void stop() {
        MinecraftForge.EVENT_BUS.unregister(listener);
    }

    @Test
    void anEntityThatMovesOrIsPutIntoTheWorldEntersItsChunk() throws Exception {
        var bus = BusBuilder.builder().build();
        EnteringChunk1710.register(bus);
        var legacy = Allocated.of(EntityItem.class);
        var modern = Allocated.standingFor(legacy, new BlockPos(-1, 70, 33));
        bus.post(new EntityJoinLevelEvent(modern, null));
        bus.post(new EnteringSection(modern, SectionPos.asLong(-1, 4, 2), SectionPos.asLong(-2, 4, 3)));
        bus.post(new EnteringSection(modern, SectionPos.asLong(-2, 4, 3), SectionPos.asLong(-2, 5, 3)));
        assertEquals(List.of("-1,2 from 0,0", "-2,3 from -1,2", "-2,3 from -2,3"), listener.seen);
        assertEquals(List.of(legacy, legacy, legacy), listener.entities);
    }

    @Test
    void aRefusedEntityEntersNoChunk() throws Exception {
        var bus = BusBuilder.builder().build();
        bus.addListener((EntityJoinLevelEvent e) -> e.setCanceled(true));
        EnteringChunk1710.register(bus);
        bus.post(new EntityJoinLevelEvent(Allocated.standingFor(Allocated.of(EntityItem.class), BlockPos.ZERO), null));
        assertEquals(List.of(), listener.seen);
    }
}
