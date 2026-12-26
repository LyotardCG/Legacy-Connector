package org.kylebeep.legacyconnector.v1_16_5.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Forge 36 called a renderer factory once: the game had one renderer per type until it closed, whatever resource reloads came. Since 1.17 every reload
 * asks the providers again, and a mod that reads the renderers at client setup ({@link EntityRenderers1165}) asks them before the first one. Mods count
 * on the single call (a constructor that registers its model under a name gives a second one no name), so a factory's renderer is kept and handed out
 * each time. A kept mob renderer must not collect layers: NeoForge's {@code AddLayers} runs on every reload, so what its listeners added goes before the
 * next one, while layers added at any other time stay, as in 1.16.
 */
public final class KeptRenderers1165 {
    private KeptRenderers1165() {}

    /** What one factory made. A call that fails or answers null is not kept: the next build tries again. */
    public static final class Slot<R> {
        private R made;

        public synchronized R get(Supplier<? extends R> factory) {
            if (made == null) made = factory.get();
            return made;
        }
    }

    /** Which layers of one renderer came from the layer event. */
    static final class EventLayers<L> {
        private final Set<L> added = Collections.newSetFromMap(new IdentityHashMap<>());
        private Set<L> before;

        /** The renderer is given to the game (again): the last event's layers go. */
        void handedOut(List<L> layers) {
            if (!added.isEmpty()) layers.removeIf(added::contains);
            added.clear();
            before = Collections.newSetFromMap(new IdentityHashMap<>());
            before.addAll(layers);
        }

        /** The event ran: the layers that were not there before are its own. */
        void eventDone(List<L> layers) {
            if (before == null) return;
            for (L layer : layers) if (!before.contains(layer)) added.add(layer);
            before = null;
        }
    }

    // renderers have identity equality
    private static final Map<LivingEntityRenderer<?, ?>, EventLayers<Object>> LAYERS = new WeakHashMap<>();

    static void install(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, KeptRenderers1165::layersAdded);
    }

    /** A kept renderer goes to the game or to a mod reading the renderers early. */
    public static void handedOut(EntityRenderer<?> renderer) {
        if (!(renderer instanceof LivingEntityRenderer<?, ?> living)) return;
        synchronized (LAYERS) {
            LAYERS.computeIfAbsent(living, r -> new EventLayers<>()).handedOut(EntityRenderers1165.layers(living));
        }
    }

    private static void layersAdded(EntityRenderersEvent.AddLayers event) {
        synchronized (LAYERS) {
            // a late renderer's own event (LateRenderers1165) holds that renderer only
            for (var type : new ArrayList<>(event.getEntityTypes())) {
                if (!(event.getRenderer(type) instanceof LivingEntityRenderer<?, ?> living)) continue;
                EventLayers<Object> known = LAYERS.get(living);
                if (known != null) known.eventDone(EntityRenderers1165.layers(living));
            }
        }
    }
}
