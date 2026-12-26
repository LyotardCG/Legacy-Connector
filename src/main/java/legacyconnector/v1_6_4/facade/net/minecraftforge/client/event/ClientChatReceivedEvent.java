package legacyconnector.v1_6_4.facade.net.minecraftforge.client.event;

import legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent;

/**
 * Facade of the 1.7.10 shim's {@code ClientChatReceivedEvent} for older mods: {@code message} was what the packet held, the component as JSON in 1.6.4,
 * the line with its formatting codes in 1.4.7 and 1.5.2. Never instantiated.
 */
public final class ClientChatReceivedEvent {
    private ClientChatReceivedEvent() {}

    private static boolean json() {
        String version = legacyconnector.v1_6_4.net.minecraft.util.Ids.modVersionOnStack();
        return version == null || "1.6.4".equals(version);
    }

    public static String mcc$get$message(legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent self) {
        return get(self, json());
    }

    /**
     * {@code event.message = text}: null drops the message. Another one was only shown in 1.6.4; the Forge of 1.4.7 and 1.5.2 asked for null and went on
     * to print the packet's own text, so it changes nothing for those.
     */
    public static void mcc$set$message(legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent self, String text) {
        set(self, text, json());
    }

    static String get(legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent self, boolean json) {
        if (self.message == null) return null;
        return json ? ChatMessageComponent.mcc$of(self.message).toJson() : legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent.mcc$codes(self.message, true);
    }

    static void set(legacyconnector.v1_7_10.net.minecraftforge.client.event.ClientChatReceivedEvent self, String text, boolean json) {
        if (text == null) self.message = null;
        else if (json && !text.equals(get(self, true))) self.message = ChatMessageComponent.createFromJson(text).mcc$toLegacy(); // the same one keeps its clicks
    }
}
