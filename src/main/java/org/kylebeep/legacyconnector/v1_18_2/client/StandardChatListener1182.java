package org.kylebeep.legacyconnector.v1_18_2.client;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.v1_18_2.migrate.ChatHud1182;
import org.kylebeep.legacyconnector.v1_18_2.migrate.LegacyChatType1182;

/**
 * 1.18.2's {@code StandardChatListener}: the step that put a message into the chat window, told the message's type and sender. 1.21.1's {@code ChatListener}
 * does this itself; {@link #around} runs {@link #handle} there, so mods' hooks of it see each message.
 */
public class StandardChatListener1182 {
    private static StandardChatListener1182 instance;
    /** 1.21.1's own adding of the message being handled (with its signature and tag), or null when a mod calls {@link #handle} itself. */
    private static Consumer<Component> pending;
    /** The same, from {@link #handle} until its own {@link #enqueueMessage} takes it: a line a hook adds on the way is another message. */
    private static Consumer<Component> adding;

    /** The chat {@link #handle} asked for, which {@link #enqueueMessage} cannot be given: a hook of that call may have answered another one. */
    private static net.minecraft.client.gui.components.ChatComponent into;

    private final Minecraft minecraft;

    public StandardChatListener1182(Minecraft minecraft) {
        this.minecraft = minecraft;
    }

    public void handle(LegacyChatType1182 type, Component message, UUID sender) {
        Consumer<Component> outer = adding; // a hook may handle a message of its own on the way
        adding = pending;
        pending = null;
        try {
            if (type != LegacyChatType1182.CHAT) this.minecraft.gui.getChat().addMessage(message);
            else {
                into = this.minecraft.gui.getChat();
                enqueueMessage(message);
            }
        } finally {
            adding = outer;
            into = null;
        }
    }

    /**
     * {@link #handle}'s {@code chat.enqueueMessage(message)}, a method the chat lost with 1.19 (T row of mixin-targets.tsv: hooks at that call come here,
     * except those that take the chat itself, {@code @Redirect} and {@code @WrapOperation}). The game's message is added with its signature and tag.
     */
    public static void enqueueMessage(Component message) {
        Consumer<Component> add = adding;
        adding = null;
        var chat = into;
        into = null;
        if (add != null && (chat == null || chat == instance.minecraft.gui.getChat())) add.accept(message);
        else ChatHud1182.enqueueMessage(chat != null ? chat : Minecraft.getInstance().gui.getChat(), message);
    }

    /** {@code add}: how the game adds this chat message; null for a system message, which {@link #handle} adds as the game does. */
    public static void around(LegacyChatType1182 type, Component message, UUID sender, Consumer<Component> add) {
        if (instance == null) instance = new StandardChatListener1182(Minecraft.getInstance());
        Consumer<Component> outer = pending; // a hook at the head of handle may show a line of its own first
        pending = add;
        try {
            instance.handle(type, message, sender);
        } finally {
            pending = outer;
        }
    }
}
