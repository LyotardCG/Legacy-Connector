package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.Lifecycle;

/**
 * DataFixerUpper 4/5's {@code DataResult.error} with a message string (1.18.2, 1.19.2); DFU 6 and later take a supplier of the message. Forward stage C
 * rows, so 1.18.2 jars reach them through the chain.
 */
public final class DataResults1192 {
    private DataResults1192() {}

    /** {@code DataResult.error(message)}. */
    public static DataResult<?> error(String message) {
        return DataResult.error(() -> message);
    }

    /** {@code DataResult.error(message, partialResult)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static DataResult<?> error(String message, Object partial) {
        return DataResult.error(() -> message, partial);
    }

    /** {@code DataResult.error(message, partialResult, lifecycle)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static DataResult<?> error(String message, Object partial, Lifecycle lifecycle) {
        return DataResult.error(() -> message, partial, lifecycle);
    }

    /** {@code DataResult.error(message, lifecycle)}. */
    public static DataResult<?> error(String message, Lifecycle lifecycle) {
        return DataResult.error(() -> message, lifecycle);
    }
}
