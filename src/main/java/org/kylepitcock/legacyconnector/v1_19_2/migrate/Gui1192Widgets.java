package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * Widget construction of Minecraft 1.19.2 on the 1.21.1 host ({@code forward/1.19.2/mc-calls.tsv}, stage 3): {@code Button}'s public constructors became
 * a protected one with a narration argument (and the builder), and {@code Button.OnTooltip} went away.
 */
public final class Gui1192Widgets {
    private Gui1192Widgets() {}

    /** {@code new Button(x, y, width, height, message, onPress)}. */
    public static Button button(int x, int y, int width, int height, Component message, Button.OnPress onPress) {
        return new LegacyButton1192(x, y, width, height, message, onPress, LegacyButtonOnTooltip.NO_TOOLTIP);
    }

    /** {@code new Button(x, y, width, height, message, onPress, onTooltip)}. */
    public static Button button(int x, int y, int width, int height, Component message, Button.OnPress onPress, LegacyButtonOnTooltip onTooltip) {
        return new LegacyButton1192(x, y, width, height, message, onPress, onTooltip);
    }

    /**
     * {@code super(x, y, width, height, message, onPress[, onTooltip])} of a 1.19.2 {@code Button} subclass becomes the protected 1.21.1 constructor; this
     * {@code =args} token supplies its narration argument (it takes the message only because a token must take an old argument).
     */
    public static Button.CreateNarration narration(Component message) {
        return LegacyButton1192.defaultNarration();
    }

    /** {@code Button.NO_TOOLTIP} read through the {@code mc-fields.tsv} row (a class method: the loader calls field helpers as class statics). */
    public static LegacyButtonOnTooltip noTooltip() {
        return LegacyButtonOnTooltip.NO_TOOLTIP;
    }

    /** {@code button.onTooltip} (a protected field of 1.19.2's Button): the callback of a button made by {@link #button}, else none. */
    public static LegacyButtonOnTooltip onTooltip(Object button) {
        return button instanceof LegacyButton1192 b ? b.legacyTooltip() : LegacyButtonOnTooltip.NO_TOOLTIP;
    }
}
