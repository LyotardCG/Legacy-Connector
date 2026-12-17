package legacyconnector.v1_20_1.net.minecraftforge.eventbus.api;

import java.lang.reflect.Type;

/** Forge 1.20.1's interface of events with a type argument (see {@link GenericEvent}). */
public interface IGenericEvent<T> {
    Type getGenericType();
}
