package legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Forge 1.7.10's ListenerList took listeners directly; they run with the bus's annotated handlers, by priority, and see cancellation. */
class ListenerList1710Test {
    @Cancelable
    static class Base extends Event {}
    static class Child extends Base {}

    @Test
    void directListenersRunInPriorityOrderAndCancel() {
        var bus = new EventBus();
        var other = new EventBus();
        var calls = new ArrayList<String>();
        IEventListener direct = event -> {
            calls.add("direct");
            event.setCanceled(true);
        };
        new Base().getListenerList().register(bus.mcc$busId(), EventPriority.HIGH, direct);
        assertTrue(bus.mcc$hasListeners(Child.class));
        assertFalse(other.mcc$hasListeners(Child.class));
        Object receiver = new Object() {
            @SubscribeEvent(receiveCanceled = true) public void receive(Child event) { calls.add("annotation " + event.isCanceled()); }
        };
        bus.register(receiver);
        assertTrue(bus.post(new Child()));
        assertEquals(List.of("direct", "annotation true"), calls);
        // the list shows the direct listener itself, after its priority marker
        assertTrue(List.of(new Child().getListenerList().getListeners(bus.mcc$busId())).contains(direct));
        new Base().getListenerList().unregister(bus.mcc$busId(), direct);
        calls.clear();
        assertFalse(bus.post(new Child()));
        assertEquals(List.of("annotation false"), calls);
    }
}
