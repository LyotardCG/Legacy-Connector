package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.common.collect.ImmutableMap;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforgespi.language.IModInfo;
import org.junit.jupiter.api.Test;

/**
 * Loss row 12 (1.16.5): a renderer bound after the dispatcher built its map joins the live map; before the build, or when the map already has one for
 * the type, nothing is built (the reload builds it from the provider map); other mods' layer listeners get an event with only that renderer.
 */
class LateRenderers1165Test {
    @Test
    void aLateRendererJoinsTheBuiltMap() {
        Map<String, String> built = ImmutableMap.of("pig", "pig renderer");
        Map<String, String> next = LateRenderers1165.with(built, "mod:golem", () -> "golem renderer");
        assertEquals(Map.of("pig", "pig renderer", "mod:golem", "golem renderer"), next);
        assertEquals("pig", next.keySet().iterator().next(), "the built renderers keep their order");
    }

    @Test
    void nothingIsBuiltBeforeTheReloadOrTwice() {
        AtomicInteger made = new AtomicInteger();
        assertNull(LateRenderers1165.with(ImmutableMap.of(), "mod:golem", () -> "x" + made.incrementAndGet()), "not built yet: the reload builds it");
        assertNull(LateRenderers1165.with(ImmutableMap.of("mod:golem", "built by the reload"), "mod:golem", () -> "x" + made.incrementAndGet()));
        assertEquals(0, made.get(), "the provider is not asked when nothing is added");
    }

    /** A mod with its own event bus, built like FML builds a mod bus (posted one priority at a time). */
    private static ModContainer mod(String id) {
        IModInfo info = (IModInfo) Proxy.newProxyInstance(IModInfo.class.getClassLoader(), new Class<?>[] {IModInfo.class},
                (proxy, method, args) -> method.getName().equals("getModId") ? id : null);
        IEventBus bus = BusBuilder.builder().allowPerPhasePost().markerType(net.neoforged.fml.event.IModBusEvent.class).build();
        return new ModContainer(info) {
            @Override
            public IEventBus getEventBus() {
                return bus;
            }
        };
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void otherModsAddTheirLayersToTheLateRendererOnlyAndAFailingOneStopsOnlyItself() {
        ModContainer broken = mod("broken");
        ModContainer layers = mod("layers");
        List<String> seen = new ArrayList<>();
        broken.getEventBus().addListener(EventPriority.HIGH, false, EntityRenderersEvent.AddLayers.class, e -> {
            seen.add("broken");
            throw new NullPointerException("expected a vanilla renderer");
        });
        layers.getEventBus().addListener(EventPriority.NORMAL, false, EntityRenderersEvent.AddLayers.class, e -> seen.add("layers " + e.getEntityTypes()));

        EntityRenderersEvent.AddLayers event = new EntityRenderersEvent.AddLayers((Map) Map.of("mod:golem", "golem renderer"), Map.of(), null);
        Consumer<Consumer<ModContainer>> inOrder = each -> List.of(broken, layers).forEach(each);
        LateRenderers1165.addLayers(event, inOrder);
        assertEquals(List.of("broken", "layers [mod:golem]"), seen, "each listener once, at its priority; the late renderer is the event's only one");
    }

    @Test
    void aStandInGivesWay() {
        var built = java.util.Map.of("orc", "nothing", "elf", "elf renderer");
        assertEquals(java.util.Map.of("elf", "elf renderer"), LateRenderers1165.withoutStandIn(built, "orc", "nothing"::equals));
        org.junit.jupiter.api.Assertions.assertSame(built, LateRenderers1165.withoutStandIn(built, "elf", "nothing"::equals));
        org.junit.jupiter.api.Assertions.assertSame(built, LateRenderers1165.withoutStandIn(built, "ent", "nothing"::equals));
        assertEquals("orc renderer", LateRenderers1165.with(LateRenderers1165.withoutStandIn(built, "orc", "nothing"::equals), "orc", () -> "orc renderer").get("orc"));
    }
}
