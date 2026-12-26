package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;

/**
 * Styled text for a legacy font renderer, which reads plain strings with section-sign codes. A code can only name 16 colours, so text in any other
 * colour is a run of its own, drawn with that colour as the {@code color} argument of the renderer's {@code drawString}.
 */
public final class FontRuns {
    /** Text with codes; {@code rgb} is the colour to draw it in, null for the colour the whole text is drawn in. */
    public record Run(String text, Integer rgb) {
        /** The {@code color} argument for this run in a text drawn with {@code color} (whose alpha stays). */
        public int color(int color) {
            return rgb == null ? color : color & 0xFF000000 | rgb;
        }
    }

    private FontRuns() {}

    /** The text cut where a colour that has no code begins or ends. */
    public static List<Run> of(FormattedCharSequence text) {
        List<Run> out = new ArrayList<>();
        StringBuilder run = new StringBuilder();
        Style[] last = {Style.EMPTY};
        text.accept((index, style, codePoint) -> {
            if (!style.equals(last[0])) {
                Integer before = ownColor(last[0]);
                if (!Objects.equals(before, ownColor(style)) && run.length() > 0) {
                    out.add(new Run(run.toString(), before));
                    run.setLength(0);
                }
                run.append(codes(style));
                last[0] = style;
            }
            run.appendCodePoint(codePoint);
            return true;
        });
        if (run.length() > 0) out.add(new Run(run.toString(), ownColor(last[0])));
        return out;
    }

    /** Styled text as one legacy string: each change of style becomes {@code §r}, the colour code, then the style codes. */
    public static String text(FormattedCharSequence text) {
        StringBuilder out = new StringBuilder();
        for (Run run : of(text)) out.append(run.text());
        return out.toString();
    }

    public static String text(FormattedText text) {
        StringBuilder out = new StringBuilder();
        Style[] last = {Style.EMPTY};
        text.visit((style, part) -> {
            if (!style.equals(last[0])) {
                out.append(codes(style));
                last[0] = style;
            }
            out.append(part);
            return Optional.empty();
        }, Style.EMPTY);
        return out.toString();
    }

    private static ChatFormatting code(TextColor color) {
        ChatFormatting format = color == null ? null : ChatFormatting.getByName(color.serialize());
        return format != null && format.isColor() ? format : null;
    }

    private static Integer ownColor(Style style) {
        TextColor color = style.getColor();
        return color == null || code(color) != null ? null : (Integer) (color.getValue() & 0xFFFFFF);
    }

    private static String codes(Style style) {
        StringBuilder b = new StringBuilder("§r");
        ChatFormatting format = code(style.getColor());
        if (format != null) b.append('§').append(format.getChar());
        if (style.isObfuscated()) b.append("§k");
        if (style.isBold()) b.append("§l");
        if (style.isStrikethrough()) b.append("§m");
        if (style.isUnderlined()) b.append("§n");
        if (style.isItalic()) b.append("§o");
        return b.toString();
    }
}
