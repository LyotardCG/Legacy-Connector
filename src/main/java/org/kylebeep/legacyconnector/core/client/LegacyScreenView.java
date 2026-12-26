package org.kylebeep.legacyconnector.core.client;

import java.util.function.Supplier;

/**
 * A screen of the game that keeps the legacy screen object standing in for it (mixed into {@code Screen}). The two hold each other, so they live and are
 * collected together: a mod's own screen that remembers the stand-in as its way back (JEI 4's recipe page) must find the game's screen behind it
 * however long it was open. A map from screens to stand-ins could not do that: it had to hold the screen weakly in the stand-in to let go of either, and
 * once the garbage collector had run, going back showed the stand-in itself, item stacks without a window around them.
 */
public interface LegacyScreenView {
    Object legacyconnector$view();

    void legacyconnector$view(Object view);

    /** The stand-in of a screen, made on first use. */
    static <T> T of(Object screen, Class<T> type, Supplier<T> make) {
        LegacyScreenView holder = screen instanceof LegacyScreenView h ? h : null;
        if (holder != null && type.isInstance(holder.legacyconnector$view())) return type.cast(holder.legacyconnector$view());
        T made = make.get();
        if (holder != null) holder.legacyconnector$view(made);
        return made;
    }

    /** The stand-in a screen has already, or null. */
    static <T> T existing(Object screen, Class<T> type) {
        return screen instanceof LegacyScreenView h && type.isInstance(h.legacyconnector$view()) ? type.cast(h.legacyconnector$view()) : null;
    }
}
