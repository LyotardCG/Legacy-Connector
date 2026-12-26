package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * A creative tab's title asked of the mod each time it is drawn, as 1.12.2 and older creative screens did: a tab that shows a filter or page names it there.
 * The game keeps one title per tab, and its usual text components keep their first drawn form too, so this one hands on to the current answer. While
 * the answer stays equal the same component is used, with its cached form. An answer that fails leaves the last good one.
 */
public final class LiveTitle implements Component {
    private final Supplier<Component> source;
    private volatile Component last;

    /** {@code first} stands until the mod's own answer can be had. */
    public LiveTitle(Component first, Supplier<Component> source) {
        this.last = first;
        this.source = source;
    }

    private Component now() {
        try {
            Component c = source.get();
            if (c != null && !c.equals(last)) last = c;
        } catch (RuntimeException | LinkageError e) {
            // the mod's state is not ready: the last answer stands
        }
        return last;
    }

    @Override
    public Style getStyle() {
        return now().getStyle();
    }

    @Override
    public ComponentContents getContents() {
        return now().getContents();
    }

    @Override
    public List<Component> getSiblings() {
        return now().getSiblings();
    }

    @Override
    public FormattedCharSequence getVisualOrderText() {
        return now().getVisualOrderText();
    }
}
