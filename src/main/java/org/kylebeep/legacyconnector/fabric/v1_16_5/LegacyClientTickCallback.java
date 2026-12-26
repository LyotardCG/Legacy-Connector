package org.kylebeep.legacyconnector.fabric.v1_16_5;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.client.Minecraft;

/** Fabric API 1.16.5's {@code ClientTickCallback}, called after each client tick: now {@code ClientTickEvents.END_CLIENT_TICK}. */
public interface LegacyClientTickCallback {
    Event<LegacyClientTickCallback> EVENT = Events.create();

    void tick(Minecraft client);

    final class Events {
        private Events() {}

        private static Event<LegacyClientTickCallback> create() {
            Event<LegacyClientTickCallback> event = EventFactory.createArrayBacked(LegacyClientTickCallback.class, listeners -> client -> {
                for (LegacyClientTickCallback listener : listeners) listener.tick(client);
            });
            ClientTickEvents.END_CLIENT_TICK.register(client -> event.invoker().tick(client));
            return event;
        }
    }
}
