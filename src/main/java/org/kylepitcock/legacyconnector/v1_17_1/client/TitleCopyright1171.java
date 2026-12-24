package org.kylepitcock.legacyconnector.v1_17_1.client;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * 1.16-1.17 {@code TitleScreen.copyrightX} / {@code copyrightWidth}: {@code init} set them from the copyright text ({@code width - copyrightWidth - 2}),
 * {@code render} drew the text there and {@code mouseClicked} opened the credits for a click on it. 1.18 made the text a {@code PlainTextButton} that
 * {@code init} adds at that same place, so the fields are its x and width: a mod moving the copyright moves the widget, which carries both the text
 * and its click area. Before {@code init} there is no widget, and the fields were 0.
 */
public final class TitleCopyright1171 {
    private TitleCopyright1171() {}

    /** The copyright widget of the title screen: the PlainTextButton showing {@code title.credits} (1.21.1's {@code COPYRIGHT_TEXT}). */
    static AbstractWidget widget(TitleScreen screen) {
        if (screen == null) return null;
        for (GuiEventListener l : screen.children()) {
            if (l instanceof PlainTextButton b && b.getMessage().getContents() instanceof TranslatableContents t && "title.credits".equals(t.getKey())) return b;
        }
        return null;
    }

    /** {@code screen.copyrightX}. */
    public static int copyrightX(TitleScreen screen) {
        AbstractWidget w = widget(screen);
        return w == null ? 0 : w.getX();
    }

    /** {@code screen.copyrightX = x}. */
    public static void setCopyrightX(TitleScreen screen, int x) {
        AbstractWidget w = widget(screen);
        if (w != null) w.setX(x);
    }

    /** {@code screen.copyrightWidth}. */
    public static int copyrightWidth(TitleScreen screen) {
        AbstractWidget w = widget(screen);
        return w == null ? 0 : w.getWidth();
    }

    /** {@code screen.copyrightWidth = width}. */
    public static void setCopyrightWidth(TitleScreen screen, int width) {
        AbstractWidget w = widget(screen);
        if (w != null) w.setWidth(width);
    }
}
