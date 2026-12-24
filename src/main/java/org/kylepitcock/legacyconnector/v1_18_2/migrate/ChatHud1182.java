package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import java.util.AbstractList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * The chat HUD of Minecraft 1.16-1.18.2 as mods called it (forward stage B, {@code forward/1.18.2/mc-calls.tsv}); 1.19 rebuilt chat around signed
 * messages and dropped these members:
 * <ul>
 *   <li>{@code Gui.handleChat(type, message, sender)}: handed the message to the listeners of its type (the chat for chat and system messages, the
 *       action bar for game info, the narrator) unless the sender was blocked; 1.21.1's chat listener does the same for a system message.</li>
 *   <li>{@code ChatComponent.enqueueMessage(message)}: queued a player message behind the chat delay option, which 1.19 removed; shown at once.</li>
 *   <li>{@code ChatComponent.scrollChat(double)}: took the wheel amount; 1.19 takes whole lines, and 1.18 added the amount truncated to a line.</li>
 *   <li>{@code GuiMessage.getMessage()}: the message of a chat line (a component in the chat's full list, the line's formatted text in its trimmed
 *       one); 1.19's record names it {@code content()}.</li>
 *   <li>{@code ChatComponent.trimmedMessages}: the wrapped lines the chat shows, a list of {@code GuiMessage<FormattedCharSequence>}; 1.19 made them
 *       {@code GuiMessage.Line} records, so a mod's read gets {@link #trimmedMessages}, a live view of {@code GuiMessage}s standing for the lines.</li>
 * </ul>
 */
public final class ChatHud1182 {
    private ChatHud1182() {}

    public static void handleChat(Gui gui, LegacyChatType1182 type, Component message, UUID sender) {
        Minecraft mc = Minecraft.getInstance();
        if (sender != null && !Util.NIL_UUID.equals(sender) && mc.getPlayerSocialManager().shouldHideMessageFrom(sender)) return;
        mc.getChatListener().handleSystemMessage(message, type == LegacyChatType1182.GAME_INFO);
    }

    public static void enqueueMessage(ChatComponent chat, Component message) {
        chat.addMessage(message);
    }

    public static void scrollChat(ChatComponent chat, double amount) {
        chat.scrollChat((int) amount);
    }

    /** The receiver is typed {@code Object}: the trimmed list holds {@code GuiMessage.Line}s, which a 1.18 mod read as {@code GuiMessage}s too. */
    public static Object getMessage(Object line) {
        if (line instanceof GuiMessage m) {
            // a message of the trimmed-lines view answers its line's text, as 1.16-1.18 GuiMessage<FormattedCharSequence> did
            GuiMessage.Line of = LINE_OF.get(m);
            return of != null ? of.content() : m.content();
        }
        if (line instanceof GuiMessage.Line l) return l.content();
        return null;
    }

    /** Line -> the message standing for it in the view, and back (weak: lines leave the chat as it trims). */
    private static final Map<GuiMessage.Line, GuiMessage> MESSAGE_FOR = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<GuiMessage, GuiMessage.Line> LINE_OF = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * {@code chat.trimmedMessages} as 1.16-1.18 had it: a live list over the chat's wrapped lines whose elements are {@code GuiMessage}s (added time,
     * the line's text, its tag); {@link #getMessage} of one answers the line's formatted text. Removing an element removes the line.
     */
    public static List<GuiMessage> trimmedMessages(ChatComponent chat) {
        return view(chat.trimmedMessages);
    }

    /** The view over a list of lines. */
    static List<GuiMessage> view(List<GuiMessage.Line> lines) {
        return new TrimmedView(lines);
    }

    /** The message standing for {@code line} (the same object each time while the line lives). */
    static GuiMessage messageFor(GuiMessage.Line line) {
        synchronized (MESSAGE_FOR) {
            GuiMessage m = MESSAGE_FOR.get(line);
            if (m == null) {
                m = new GuiMessage(line.addedTime(), text(line.content()), null, line.tag());
                MESSAGE_FOR.put(line, m);
                LINE_OF.put(m, line);
            }
            return m;
        }
    }

    /** A formatted sequence as a component: one literal part per run of the same style. */
    static Component text(FormattedCharSequence sequence) {
        MutableComponent out = Component.empty();
        StringBuilder run = new StringBuilder();
        Style[] style = {null};
        sequence.accept((index, s, codePoint) -> {
            if (style[0] != null && !s.equals(style[0])) {
                out.append(Component.literal(run.toString()).withStyle(style[0]));
                run.setLength(0);
            }
            style[0] = s;
            run.appendCodePoint(codePoint);
            return true;
        });
        if (run.length() > 0) out.append(Component.literal(run.toString()).withStyle(style[0]));
        return out;
    }

    private static final class TrimmedView extends AbstractList<GuiMessage> {
        private final List<GuiMessage.Line> lines;

        TrimmedView(List<GuiMessage.Line> lines) {
            this.lines = lines;
        }

        @Override
        public GuiMessage get(int index) {
            return messageFor(lines.get(index));
        }

        @Override
        public int size() {
            return lines.size();
        }

        @Override
        public GuiMessage remove(int index) {
            return messageFor(lines.remove(index));
        }
    }
}
