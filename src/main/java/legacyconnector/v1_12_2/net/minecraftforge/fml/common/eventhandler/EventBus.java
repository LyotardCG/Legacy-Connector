package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

import java.lang.annotation.Annotation;
import org.kylebeep.legacyconnector.core.event.ReflectiveEventBus;

public class EventBus implements IEventExceptionHandler {
    private static final ReflectiveEventBus.Adapter ADAPTER = new ReflectiveEventBus.Adapter() {
        @Override
        public Class<? extends Annotation> subscribeAnnotation() {
            return SubscribeEvent.class;
        }

        @Override
        public Class<?> eventBaseClass() {
            return Event.class;
        }

        @Override
        public int priority(Annotation subscribe) {
            return 4 - ((SubscribeEvent) subscribe).priority().ordinal();
        }

        @Override
        public boolean receiveCanceled(Annotation subscribe) {
            return ((SubscribeEvent) subscribe).receiveCanceled();
        }

        @Override
        public boolean isCanceled(Object event) {
            return ((Event) event).isCanceled();
        }

        @Override
        public Object currentOwnerToken() {
            return org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.active();
        }

        @Override
        public Object enter(Object ownerToken) {
            var previous = org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.active();
            org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.setActive((org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122) ownerToken);
            return org.kylebeep.legacyconnector.v1_12_2.client.RenderShift1122.worldLast && org.kylebeep.legacyconnector.v1_12_2.client.ClientEvents1122.enterOwner(ownerToken)
                    ? new Shifted(previous) : previous;
        }

        @Override
        public void exit(Object saved) {
            if (saved instanceof Shifted shifted) {
                org.kylebeep.legacyconnector.v1_12_2.client.ClientEvents1122.exitOwner(true);
                saved = shifted.previous();
            }
            org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122.setActive((org.kylebeep.legacyconnector.v1_12_2.LegacyModContainer1122) saved);
        }
    };

    /** The previous owner of a handler run whose drawing was moved (see ClientEvents1122.enterOwner). */
    private record Shifted(Object previous) {}

    private static final java.util.concurrent.ConcurrentHashMap<Integer, EventBus> BUSES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.atomic.AtomicInteger NEXT_ID = new java.util.concurrent.atomic.AtomicInteger();
    // Forge exposes these fields to coremods which install prebuilt IEventListeners.
    private final int busID = NEXT_ID.getAndIncrement();
    private final java.util.concurrent.ConcurrentHashMap<Object, java.util.ArrayList<IEventListener>> listeners = new java.util.concurrent.ConcurrentHashMap<>();
    final ReflectiveEventBus delegate;

    // Forge's fields: mods that post an event listener by listener read both
    private IEventExceptionHandler exceptionHandler = this;
    private boolean shutdown;

    static EventBus mcc$byId(int bus) {
        return BUSES.get(bus);
    }

    void mcc$clear() {
        listeners.clear();
        delegate.clear(null);
    }

    public EventBus() {
        this("legacy-1.12.2");
    }

    public EventBus(String name) {
        delegate = new ReflectiveEventBus(name, ADAPTER);
        delegate.onFailure(this::mcc$failed);
        BUSES.put(busID, this);
    }

    /** A bus whose listeners' failures go to {@code handler}, then to the poster. */
    public EventBus(IEventExceptionHandler handler) {
        this();
        exceptionHandler = java.util.Objects.requireNonNull(handler, "EventBus exception handler can not be null");
    }

    /**
     * A listener failed. A mod's own handler is told, and the failure thrown on, as in Forge. Forge did that on every bus, which ended the game;
     * on a bus without a handler of its own the layer writes the failure to the log and goes on with the next listener (one old mod must not
     * take the game down).
     */
    private void mcc$failed(Object event, java.util.List<ReflectiveEventBus.ListenerView> reached, int index, Throwable failure) {
        IEventExceptionHandler handler = exceptionHandler;
        if (handler == null || handler == this && !mcc$handlesFailures()) return;
        handler.handleException(this, (Event) event, ListenerList.mcc$listeners(reached), index, failure);
        com.google.common.base.Throwables.throwIfUnchecked(failure);
        throw new RuntimeException(failure);
    }

    /** Whether this is a mod's subclass with a {@link #handleException} of its own. */
    private boolean mcc$handlesFailures() {
        if (getClass() == EventBus.class) return false;
        try {
            return getClass().getMethod("handleException", EventBus.class, Event.class, IEventListener[].class, int.class, Throwable.class).getDeclaringClass() != EventBus.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** Forge's own handler: writes the failure and the listeners to the log. */
    @Override
    public void handleException(EventBus bus, Event event, IEventListener[] listeners, int index, Throwable throwable) {
        var log = legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog.log;
        log.error("Exception caught during firing event {}:", event, throwable);
        log.error("Index: {} Listeners:", index);
        for (int i = 0; i < listeners.length; i++) log.error("{}: {}", i, listeners[i]);
    }

    /** Ends the bus: later events reach nobody. */
    public void shutdown() {
        legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog.log.warn("EventBus {} shutting down - future events will not be posted.", busID);
        shutdown = true;
    }

    public void register(Object target) {
        delegate.register(target);
    }

    public void unregister(Object target) {
        var direct = listeners.remove(target);
        if (direct != null) direct.forEach(delegate::unregister);
        delegate.unregister(target);
    }

    /** @return true if the event was canceled */
    public boolean post(Event event) {
        if (shutdown) return false;
        if (event instanceof org.kylebeep.legacyconnector.v1_12_2.bridge.CrossEvent1122 carried) return carried.postHome(); // another version's event: its listeners are on its own bus
        return delegate.post(event);
    }

    /** Bridge helper: a server or world tick; a handler whose mod is generating a chunk at the moment runs a little later. */
    public void mcc$postTick(Event event) {
        delegate.postTick(event);
    }

    /** Bridge helper: runs the action once a listener of the event type exists. */
    public void mcc$whenListened(Class<? extends Event> type, Runnable action) {
        delegate.whenListened(type, action);
    }

    /** Bridge helper: avoids building legacy event objects nobody listens to. */
    public boolean mcc$hasListeners(Class<? extends Event> type) {
        return delegate.hasListeners(type);
    }
}
