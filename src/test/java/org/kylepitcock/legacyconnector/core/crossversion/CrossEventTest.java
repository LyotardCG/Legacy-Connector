package org.kylepitcock.legacyconnector.core.crossversion;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.CrossEvent1122;

/**
 * A 1.12.2 add-on posting 1.7.10 Botania's event on 1.12.2's bus ({@code MinecraftForge.EVENT_BUS.post(new TinyPotatoRenderEvent(...))}): the
 * event travels as a 1.12.2 carrier, and posting the carrier posts the event itself on 1.7.10's bus, where its listeners are.
 */
class CrossEventTest {
    /** A 1.7.10 mod's event. */
    static class FoundEvent extends legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event {}

    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void anotherVersionsEventTravelsAsACarrier() {
        FoundEvent event = new FoundEvent();
        Object carried = CrossVersion.convert(event, legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event.class);
        CrossEvent1122 carrier = assertInstanceOf(CrossEvent1122.class, carried);
        assertSame(event, carrier.foreign());
    }

    @Test
    void aCarrierPostedHerePostsTheEventOnItsOwnBus() {
        FoundEvent event = new FoundEvent();
        List<Object> heard = new ArrayList<>();
        CrossEvent1122 carrier = new CrossEvent1122(event, e -> heard.add(e));
        assertTrue(legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(carrier), "the result is the event's own");
        assertSame(event, heard.getFirst(), "posted on its own version's bus, not to this bus's listeners");
    }
}
