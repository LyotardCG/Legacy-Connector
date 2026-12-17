package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import org.junit.jupiter.api.Test;

/** {@code IEventBus.addListener(Consumer)} calls of translated 1.20.1 mods go through {@link ForgeApi1201#addListenerSafe}. */
class AddListenerSafe1201Test {
    public static class Ping extends Event {}

    /** The shape of a wrapping listener (LoadGuard1201.guard): only the erased type is left on the wrapper. */
    private static <T extends Event> Consumer<T> wrap(Consumer<T> listener) {
        return event -> listener.accept(event);
    }

    @Test
    void eventTypeIsReadFromTheModsOwnListener() {
        Consumer<Ping> listener = event -> {};
        assertSame(Ping.class, ForgeApi1201.listenerEventType(listener));
        // the wrapper alone says Event (abstract: NeoForge refuses it), or nothing: the type must be read before wrapping
        Class<?> wrapped = ForgeApi1201.listenerEventType(wrap(listener));
        if (wrapped != null) assertSame(Event.class, wrapped);
        // which NeoForge refuses when it is handed the wrapper alone
        IEventBus bus = BusBuilder.builder().build();
        assertThrows(RuntimeException.class, () -> bus.addListener(wrap(listener)));
    }

    @Test
    void methodReferenceListenerIsDelivered() {
        IEventBus bus = BusBuilder.builder().build();
        AtomicInteger calls = new AtomicInteger();
        ForgeApi1201.addListenerSafe(bus, (Consumer<Ping>) e -> calls.incrementAndGet());
        ForgeApi1201.addListenerSafe(bus, EventPriority.HIGH, (Consumer<Ping>) e -> calls.incrementAndGet());
        ForgeApi1201.addListenerSafe(bus, EventPriority.LOW, true, (Consumer<Ping>) e -> calls.incrementAndGet());
        bus.post(new Ping());
        assertEquals(3, calls.get());
    }

    @Test
    void abstractEventGivenAsAClassIsSpreadOverItsSubclasses() {
        // rsgauges: bus.addListener(priority, receiveCanceled, PlayerInteractEvent.class, handler); NeoForge refuses the abstract class itself
        IEventBus bus = BusBuilder.builder().build();
        Class<net.neoforged.neoforge.event.entity.player.PlayerInteractEvent> type = net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.class;
        assertThrows(IllegalArgumentException.class, () -> bus.addListener(EventPriority.NORMAL, false, type, e -> {}));
        ForgeApi1201.addListenerSafe(bus, EventPriority.NORMAL, false, type, e -> {});
        assertEquals(true, ForgeApi1201.concreteEvents(type).contains(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock.class));
    }

    @Test
    void notAnEventListenerHasNoType() {
        Consumer<String> other = s -> {};
        assertNull(ForgeApi1201.listenerEventType(other));
    }
}
