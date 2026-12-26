package org.kylebeep.legacyconnector.v1_6_4.bridge;

import legacyconnector.v1_7_10.net.minecraft.client.network.NetHandlerPlayClient;
import legacyconnector.v1_7_10.net.minecraft.util.ChatComponentText;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.common.MinecraftForge;

/** The client's half of {@link ChatListeners164}: a class of its own, so a server never loads the client event. */
final class ChatListenersClient164 {
    private ChatListenersClient164() {}

    static void listen() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, ChatListenersClient164::onChat);
    }

    private static void onChat(ClientChatReceivedEvent e) {
        // the line above the hotbar was no chat packet
        if (e instanceof ClientChatReceivedEvent.System system && system.isOverlay()) return;
        ChatListeners164.Received before = new Message(IChatComponent.mcc$fromModern(org.kylebeep.legacyconnector.core.ChatLines.received(e.getBoundChatType(), e.getMessage())));
        ChatListeners164.Received after = ChatListeners164.clientMessage(NetHandlerPlayClient.INSTANCE, before);
        if (after == null) e.setCanceled(true);
        else if (after != before) e.setMessage(((Message) after).component().mcc$toModern());
    }

    private record Message(IChatComponent component) implements ChatListeners164.Received {
        @Override
        public String json() {
            return legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent.mcc$of(component).toJson();
        }

        @Override
        public String text() {
            return legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent.mcc$codes(component, true);
        }

        @Override
        public ChatListeners164.Received ofJson(String json) {
            return new Message(legacyconnector.v1_6_4.net.minecraft.util.ChatMessageComponent.createFromJson(json).mcc$toLegacy());
        }

        @Override
        public ChatListeners164.Received ofText(String text) {
            return new Message(new ChatComponentText(text));
        }
    }
}
