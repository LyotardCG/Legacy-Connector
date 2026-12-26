package org.kylebeep.legacyconnector.v1_7_10.client;

/**
 * A 1.7.10 option legacy code may write without the modern option following: legacy reads get the written value back for as long as the modern option
 * stays where it was, and the player's next change of it counts again. Read by chunk threads too, hence one volatile record.
 */
public final class WrittenOption<T> {
    private record Written<T>(T value, T modern) {}

    private volatile Written<T> written;

    /** What legacy code sees while the modern option is {@code modern}. */
    public T read(T modern) {
        Written<T> w = written;
        if (w == null) return modern;
        if (w.modern.equals(modern)) return w.value;
        written = null;
        return modern;
    }

    /** A legacy write while the modern option is {@code modern}. */
    public void write(T value, T modern) {
        written = value.equals(modern) ? null : new Written<>(value, modern);
    }
}
