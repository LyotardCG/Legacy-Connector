package org.kylebeep.legacyconnector.core.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The lines of the chat window as pieces of text, for the old {@code GuiNewChat.getChatComponent}, which answered the piece under the mouse with its
 * words. The modern chat keeps a wrapped line as styled characters only: neighbouring pieces that look and act the same are one piece here.
 */
public final class ChatPieces {
    private ChatPieces() {}

    /** The piece at a place on the screen (GUI pixels from the top left), null when there is none. */
    public static Component under(double x, double y) {
        Minecraft mc = Minecraft.getInstance();
        var chat = mc.gui.getChat();
        double across = chat.screenToChatX(x);
        int line = chat.getMessageLineIndexAt(across, chat.screenToChatY(y));
        if (line < 0 || line >= chat.trimmedMessages.size()) return null;
        return at(chat.trimmedMessages.get(line).content(), Mth.floor(across), mc.font.getSplitter()::stringWidth);
    }

    /** The piece of a line that is {@code x} pixels in, null behind its end. */
    public static Component at(FormattedCharSequence line, int x, ToDoubleFunction<Component> width) {
        double end = 0;
        for (Component piece : of(line)) {
            end += width.applyAsDouble(piece);
            if (end > x) return piece;
        }
        return null;
    }

    /** A line as texts, one for each stretch of the same style. */
    public static List<Component> of(FormattedCharSequence line) {
        List<Component> out = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        Style[] style = {Style.EMPTY};
        line.accept((index, s, codePoint) -> {
            if (!s.equals(style[0])) {
                if (!run.isEmpty()) out.add(Component.literal(run.toString()).withStyle(style[0]));
                run.setLength(0);
                style[0] = s;
            }
            run.appendCodePoint(codePoint);
            return true;
        });
        if (!run.isEmpty()) out.add(Component.literal(run.toString()).withStyle(style[0]));
        return out;
    }
}
