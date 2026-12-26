package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A mod whose loading stopped somewhere lacks names it did not give up: the world is asked about them ({@link WorldQuestion#failed}). */
class IncompleteModTest {
    private final LegacyModRecord mod = mod("1.12.2", "icmod"), other = mod("1.12.2", "icother"), older = mod("1.7.10", "icolder");

    private static LegacyModRecord mod(String version, String id) {
        var meta = new JsonObject();
        meta.addProperty("modernId", id);
        return new LegacyModRecord(version, id, "example.Main", null, null, meta);
    }

    @BeforeEach
    @AfterEach
    void forget() {
        LegacyLifecycle.forgetIncomplete();
    }

    @Test
    void aModThatStoppedInALaterStepIsNotComplete() {
        for (String step : new String[] {"preInit", "init", "imc", "postInit", "loadComplete"}) {
            LegacyLifecycle.forgetIncomplete();
            LegacyLifecycle.phase(List.of(mod, other), step, m -> {
                if (m == mod) throw new IllegalStateException("test");
            });
            assertTrue(LegacyLifecycle.isIncomplete(mod), step);
            assertTrue(WorldQuestion.failed("icmod"), step);
            assertFalse(LegacyLifecycle.isIncomplete(other), step);
            assertFalse(WorldQuestion.failed("icother"), step);
        }
    }

    /** A handler of a registry event that throws is only logged: the rest of what it registers is missing. */
    @Test
    void aModWhoseHandlerThrewWhileLoadingIsNotComplete() throws Exception {
        mod.platformData = new Object();
        var field = LegacyMods.class.getDeclaredField("MODS");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        var mods = (List<LegacyModRecord>) field.get(null);
        mods.add(mod);
        try {
            var bus = new org.kylebeep.legacyconnector.core.event.ReflectiveEventBus("test", new Adapter(mod.platformData));
            bus.register(new Handler());
            bus.post(new Event());
            assertFalse(LegacyLifecycle.isIncomplete(mod), "the game runs: nothing is registered any more");
            LegacyLifecycle.loading(true);
            bus.post(new Event());
            assertTrue(LegacyLifecycle.isIncomplete(mod));
            assertTrue(WorldQuestion.failed("icmod"));
        } finally {
            mods.remove(mod);
        }
    }

    public static class Event {}

    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
    public @interface Subscribe {}

    public static class Handler {
        @Subscribe
        public void on(Event event) {
            throw new IllegalStateException("test");
        }
    }

    private record Adapter(Object token) implements org.kylebeep.legacyconnector.core.event.ReflectiveEventBus.Adapter {
        @Override
        public Class<? extends java.lang.annotation.Annotation> subscribeAnnotation() {
            return Subscribe.class;
        }

        @Override
        public Class<?> eventBaseClass() {
            return Event.class;
        }

        @Override
        public int priority(java.lang.annotation.Annotation subscribe) {
            return 0;
        }

        @Override
        public boolean receiveCanceled(java.lang.annotation.Annotation subscribe) {
            return false;
        }

        @Override
        public boolean isCanceled(Object event) {
            return false;
        }

        @Override
        public Object currentOwnerToken() {
            return token;
        }
    }

    @Test
    void aVersionWhoseRegistryEventsStoppedHasNoCompleteMod() {
        LegacyPlatform platform = (LegacyPlatform) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {LegacyPlatform.class}, (p, m, args) -> {
            if (m.getName().equals("version")) return "1.12.2";
            throw new IllegalStateException("test");
        });
        LegacyLifecycle.registryEvents(List.of(platform));
        assertTrue(LegacyLifecycle.isIncomplete(mod));
        assertFalse(LegacyLifecycle.isIncomplete(older));
    }
}
