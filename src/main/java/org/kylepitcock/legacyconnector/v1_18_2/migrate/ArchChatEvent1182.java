package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ServerChatEvent;

/**
 * {@code dev.architectury.event.events.common.ChatEvent} of Architectury 4 (1.18.2): one event, {@code SERVER}, fired for every chat message a
 * player sends, whose listeners may change the message (raw and filtered) or cancel it. Architectury 6 split it into {@code DECORATE} and
 * {@code RECEIVED} with other listener types, so the native Architectury 13 has no {@code SERVER}; the translator renames the class here
 * ({@code forward/1.18.2/lib-classes.tsv}), and this event is fired from NeoForge's {@link ServerChatEvent} as Architectury 4 fired it from Forge's:
 * a listener's {@code interruptFalse} cancels the message, the raw component it leaves is the message sent.
 */
public final class ArchChatEvent1182 {
    public static final Event<Server> SERVER = EventFactory.createEventResult(Server.class);

    static {
        NeoForge.EVENT_BUS.addListener(ArchChatEvent1182::onChat);
    }

    private ArchChatEvent1182() {
    }

    private static void onChat(ServerChatEvent event) {
        Component message = event.getMessage();
        Chat chat = new Chat(message, message);
        EventResult result = SERVER.invoker().process(event.getPlayer(), FilteredText1182.passThrough(event.getRawText()), chat);
        if (result.isFalse()) event.setCanceled(true);
        else if (chat.raw != message) event.setMessage(chat.raw);
    }

    /** Architectury 4's {@code ChatEvent.Server}. */
    @FunctionalInterface
    public interface Server {
        EventResult process(ServerPlayer player, FilteredText1182 message, ChatComponent component);
    }

    /** Architectury 4's {@code ChatEvent.ChatComponent}: the message as a component, raw and filtered. */
    public interface ChatComponent {
        Component getRaw();

        Component getFiltered();

        void setRaw(Component raw);

        void setFiltered(Component filtered);
    }

    private static final class Chat implements ChatComponent {
        Component raw;
        Component filtered;

        Chat(Component raw, Component filtered) {
            this.raw = raw;
            this.filtered = filtered;
        }

        @Override
        public Component getRaw() {
            return raw;
        }

        @Override
        public Component getFiltered() {
            return filtered;
        }

        @Override
        public void setRaw(Component raw) {
            this.raw = raw;
        }

        @Override
        public void setFiltered(Component filtered) {
            this.filtered = filtered;
        }
    }
}
