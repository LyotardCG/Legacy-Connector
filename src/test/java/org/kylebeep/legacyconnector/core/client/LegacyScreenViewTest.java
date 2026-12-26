package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.ref.Reference;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** A game screen and the legacy screen standing in for it live and die together. */
class LegacyScreenViewTest {
    /** As the mixin makes every screen. */
    private static final class Screen implements LegacyScreenView {
        private Object view;

        @Override
        public Object legacyconnector$view() {
            return view;
        }

        @Override
        public void legacyconnector$view(Object view) {
            this.view = view;
        }
    }

    private record View(Screen modern) {}

    private static void collect(WeakReference<?> until) {
        for (int i = 0; i < 50 && (until == null || until.get() != null); i++) {
            System.gc();
            if (until == null && i > 3) return;
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    @Test
    void theWayBackKeepsTheScreenWhileAnotherIsOpen() {
        Screen screen = new Screen();
        WeakReference<Screen> seen = new WeakReference<>(screen);
        View parent = view(screen); // JEI 4's recipe page remembers the stand-in; the game shows the page and forgets the screen
        screen = null;
        collect(null);
        assertNotNull(parent.modern());
        assertSame(seen.get(), parent.modern());
        assertSame(parent, view(parent.modern()), "the same stand-in when it is open again");
    }

    @Test
    void neitherIsKeptOnceNobodyRemembersThem() {
        Screen screen = new Screen();
        WeakReference<View> view = new WeakReference<>(view(screen));
        WeakReference<Screen> modern = new WeakReference<>(screen);
        Reference.reachabilityFence(screen);
        screen = null;
        collect(modern);
        assertNull(modern.get());
        assertNull(view.get());
    }

    private static View view(Screen screen) {
        return LegacyScreenView.of(screen, View.class, () -> new View(screen));
    }

    /** No stand-in of the 1.12.2 family may lose its screen: every one of them holds it strongly. */
    @Test
    void noStandInHoldsItsScreenWeakly() throws Exception {
        List<String> weak = new ArrayList<>();
        for (String outer : new String[] {"ModernScreens1122", "ScreenEvents1122$View"}) {
            Class<?> c = Class.forName("org.kylebeep.legacyconnector.v1_12_2.client." + outer, false, getClass().getClassLoader());
            List<Class<?>> all = new ArrayList<>(List.of(c.getDeclaredClasses()));
            all.add(c);
            for (Class<?> k : all) {
                for (var f : k.getDeclaredFields()) if (Reference.class.isAssignableFrom(f.getType())) weak.add(k.getName() + "." + f.getName());
            }
        }
        assertEquals(List.of(), weak);
    }
}
