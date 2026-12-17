package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.GenericEvent;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import org.junit.jupiter.api.Test;

/** Forge's generic events on NeoForge's bus: delivered only to listeners of their type, as on Forge. */
class GenericEvent1201Test {
    public static class RegEvent<T> extends GenericEvent<T> {
        final String id;

        public RegEvent(Class<T> type, String id) {
            super(type);
            this.id = id;
        }
    }

    public static class Untyped extends GenericEvent<Object> {
    }

    @Test
    void theGuardComparesTheGenericTypeByName() {
        assertFalse(ForgeApi1201.genericMismatch(new RegEvent<>(String.class, "a"), "java.lang.String"));
        assertTrue(ForgeApi1201.genericMismatch(new RegEvent<>(Integer.class, "b"), "java.lang.String"));
        assertTrue(ForgeApi1201.genericMismatch(new Untyped(), "java.lang.Object"));
        assertFalse(ForgeApi1201.genericMismatch(new Object(), "java.lang.String"));
    }

    @Test
    void genericListenersGetOnlyTheirType() {
        IEventBus bus = BusBuilder.builder().build();
        List<String> got = new ArrayList<>();
        ForgeApi1201.<RegEvent<?>>busAddGenericListener(bus, String.class, EventPriority.NORMAL, false, (Class) RegEvent.class, e -> got.add(e.id));
        bus.post(new RegEvent<>(String.class, "string"));
        bus.post(new RegEvent<>(Integer.class, "integer"));
        assertEquals(List.of("string"), got);
    }
    /** A listener for the attach event typed as GenericEvent (the bus cannot read a method reference's type): it gets the attach events of its type. */
    @Test
    void anAttachEventReachesAGenericEventListenerFilteredByItsObject() {
        IEventBus bus = BusBuilder.builder().build();
        List<Object> got = new ArrayList<>();
        ForgeApi1201.<GenericEvent<?>>busAddGenericListener(bus, CharSequence.class, EventPriority.NORMAL, false,
                (Class) legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent.class,
                e -> got.add(((legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent<?>) e).getObject()));
        bus.post(new legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent<>("text"));
        bus.post(new legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent<>(7));
        assertEquals(List.of("text"), got);
        assertFalse(ForgeApi1201.genericMismatch(new legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent<>("text"), "java.lang.Integer"),
                "attach handlers have their own guard");
    }
    /**
     * The loader's typed overloads (GenericListenerType1201: the event class read from the handler lambda, no typetools) together with the attach
     * event as a GenericEvent: a handler typed for a registry event never gets attach events, a handler typed GenericEvent gets both kinds, each
     * filtered once (the attach event by its object, the registry event by its type).
     */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void typedHandlersAndTheAttachEventFilterOnce() {
        IEventBus bus = BusBuilder.builder().build();
        List<String> register = new ArrayList<>();
        List<Object> generic = new ArrayList<>();
        ForgeApi1201.<RegEvent<?>>busAddGenericListener(bus, String.class, e -> register.add(e.id), (Class) RegEvent.class);
        ForgeApi1201.<GenericEvent<?>>busAddGenericListener(bus, String.class, EventPriority.NORMAL,
                e -> generic.add(e instanceof RegEvent<?> r ? r.id : ((legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent<?>) e).getObject()),
                (Class) GenericEvent.class);
        bus.post(new legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent<>("text"));
        bus.post(new legacyconnector.v1_20_1.net.minecraftforge.event.AttachCapabilitiesEvent<>(7));
        bus.post(new RegEvent<>(String.class, "string"));
        bus.post(new RegEvent<>(Integer.class, "integer"));
        assertEquals(List.of("string"), register);
        assertEquals(List.of("text", "string"), generic);
    }
}
