package legacyconnector.v1_20_1.net.minecraftforge.eventbus.api;

import java.lang.reflect.Type;
import net.minecraftforge.eventbus.api.Event;

/**
 * Forge 1.20.1's event with a type argument (NeoForge 1.21.1's bus has none). Mods extend it for their own events ({@code SomeEvent<T> extends
 * GenericEvent<T>}) and post them on NeoForge's bus. Forge delivered such an event only to handlers declared for its generic type; the layer keeps that
 * with a guard at the head of annotated handlers and in {@code addGenericListener} ({@code ForgeApi1201.genericMismatch}).
 */
public class GenericEvent<T> extends Event implements IGenericEvent<T> {
    private Class<T> type;

    public GenericEvent() {
    }

    protected GenericEvent(Class<T> type) {
        this.type = type;
    }

    @Override
    public Type getGenericType() {
        return type;
    }
}
