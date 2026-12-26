package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

/** Told when a listener of an {@link EventBus} fails; the failure is thrown on to the poster afterwards. */
public interface IEventExceptionHandler {
    /**
     * @param listeners every listener the event was going to
     * @param index the one that failed
     */
    void handleException(EventBus bus, Event event, IEventListener[] listeners, int index, Throwable throwable);
}
