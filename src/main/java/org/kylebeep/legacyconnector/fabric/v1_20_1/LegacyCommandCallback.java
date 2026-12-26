package org.kylebeep.legacyconnector.fabric.v1_20_1;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/** Fabric API's {@code CommandRegistrationCallback} of command api v1 (deprecated since 1.19, gone in 1.21), called from the one of v2. */
@FunctionalInterface
public interface LegacyCommandCallback {
    Event<LegacyCommandCallback> EVENT = Hook.create();

    void register(CommandDispatcher<CommandSourceStack> dispatcher, boolean dedicated);

    /** The event; Fabric API's is listened to from the moment a mod first names this one. */
    final class Hook {
        private Hook() {}

        static Event<LegacyCommandCallback> create() {
            Event<LegacyCommandCallback> event = EventFactory.createArrayBacked(LegacyCommandCallback.class, callbacks -> (dispatcher, dedicated) -> {
                for (LegacyCommandCallback callback : callbacks) callback.register(dispatcher, dedicated);
            });
            CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) ->
                    event.invoker().register(dispatcher, selection == Commands.CommandSelection.DEDICATED));
            return event;
        }
    }
}
