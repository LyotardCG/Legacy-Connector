package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.kylebeep.legacyconnector.core.FontRuns;

/**
 * Drawn text cut where text with a DragonAPI font key ({@link LegacyText#literal}) begins or ends: a name inside a longer line, or one that was wrapped.
 *
 * @param key the font key (two characters), null for text of the game's font
 */
public record FontKeyPieces(FormattedCharSequence text, String key) {

    /** The pieces in order, or null when no part has a font key. */
    public static List<FontKeyPieces> of(FormattedCharSequence text) {
        // most text has none: look before anything is copied
        boolean[] keyed = {false}; // accept's own result is no use: vanilla's default language answers the wrong way round
        text.accept((index, style, codePoint) -> !(keyed[0] |= LegacyText.fontKeyText(style) != null));
        if (!keyed[0]) return null;
        List<FontKeyPieces> out = new ArrayList<>();
        List<FormattedCharSequence> chars = new ArrayList<>();
        String[] last = {null};
        text.accept((index, style, codePoint) -> {
            String key = key(style);
            if (!Objects.equals(key, last[0]) && !chars.isEmpty()) {
                out.add(new FontKeyPieces(FormattedCharSequence.composite(List.copyOf(chars)), last[0]));
                chars.clear();
            }
            last[0] = key;
            chars.add(FormattedCharSequence.codepoint(codePoint, style));
            return true;
        });
        if (!chars.isEmpty()) out.add(new FontKeyPieces(FormattedCharSequence.composite(List.copyOf(chars)), last[0]));
        return out;
    }

    /** What the legacy font renderer is given: each run with the key in front, which chooses the font and is not drawn. */
    public List<FontRuns.Run> runs() {
        List<FontRuns.Run> runs = FontRuns.of(text);
        if (key == null) return runs;
        List<FontRuns.Run> out = new ArrayList<>(runs.size());
        for (FontRuns.Run run : runs) out.add(new FontRuns.Run(key + run.text(), run.rgb()));
        return out;
    }

    private static String key(Style style) {
        String original = LegacyText.fontKeyText(style);
        if (original == null) return null;
        int at = original.indexOf(LegacyText.FONT_KEY);
        return at < 0 || at + 2 > original.length() ? null : original.substring(at, at + 2);
    }
}
