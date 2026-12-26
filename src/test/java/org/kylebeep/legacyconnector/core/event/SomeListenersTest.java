package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Test;

/** An event that names its listeners reaches those only, whether they are objects or classes with static handlers. */
class SomeListenersTest {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public @interface Subscribe {}

    public static class BaseEvent {
        boolean canceled;
    }

    /** Sent without a target it leaves the older listeners out. */
    public static final class Use extends BaseEvent implements SomeListeners {
        final boolean target;

        Use(boolean target) {
            this.target = target;
        }

        @Override
        public boolean mcc$reaches(Class<?> listener) {
            return target || listener != Older.class && listener != OlderStatic.class;
        }
    }

    public static final class Older {
        int calls;

        @Subscribe
        public void on(Use event) {
            calls++;
            event.canceled = true;
        }
    }

    public static final class OlderStatic {
        static int calls;

        @Subscribe
        public static void on(Use event) {
            calls++;
        }
    }

    public static final class Newer {
        int calls;

        @Subscribe
        public void on(Use event) {
            calls++;
        }
    }

    private static final ReflectiveEventBus.Adapter ADAPTER = new ReflectiveEventBus.Adapter() {
        @Override
        public Class<? extends Annotation> subscribeAnnotation() {
            return Subscribe.class;
        }

        @Override
        public Class<?> eventBaseClass() {
            return BaseEvent.class;
        }

        @Override
        public int priority(Annotation subscribe) {
            return 0;
        }

        @Override
        public boolean receiveCanceled(Annotation subscribe) {
            return true;
        }

        @Override
        public boolean isCanceled(Object event) {
            return ((BaseEvent) event).canceled;
        }
    };

    @Test
    void onlyTheNamedListenersRun() {
        var bus = new ReflectiveEventBus("test-some-listeners", ADAPTER);
        var older = new Older();
        var newer = new Newer();
        OlderStatic.calls = 0;
        bus.register(older);
        bus.register(OlderStatic.class);
        bus.register(newer);

        assertFalse(bus.post(new Use(false)), "a listener that is left out cannot cancel");
        assertEquals(0, older.calls);
        assertEquals(0, OlderStatic.calls);
        assertEquals(1, newer.calls);

        assertTrue(bus.post(new Use(true)));
        assertEquals(1, older.calls);
        assertEquals(1, OlderStatic.calls);
        assertEquals(2, newer.calls);
    }
}
