package org.kylebeep.legacyconnector.core.event;

/** An event that not every listener was sent in its own version of the game: asked once per listener, before it runs. */
public interface SomeListeners {
    /** Whether the listener of this class gets the event. */
    boolean mcc$reaches(Class<?> listener);
}
