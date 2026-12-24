package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The receiver's own legacy-signature method, for facades of 1.7.10 interfaces that 1.4.7-1.6.4 code calls with an older signature.
 * When the implementation is itself a legacy class of that version (the original mod hosted, not bridged), it declares the old method
 * and the facade must call it as is: the 1.7.10 form the facade would convert to is not implemented there.
 */
public final class OwnLegacyMethods {
    private OwnLegacyMethods() {}

    private record Key(Class<?> owner, String name, java.util.List<Class<?>> params) {}

    private static final Map<Key, Optional<Method>> CACHE = new ConcurrentHashMap<>();

    /** The public, non-abstract method {@code name(params)} of the receiver's class, or null. */
    public static Method find(Object receiver, String name, Class<?>... params) {
        if (receiver == null) return null;
        Key key = new Key(receiver.getClass(), name, Arrays.asList(params));
        return CACHE.computeIfAbsent(key, k -> {
            try {
                Method m = k.owner().getMethod(k.name(), params);
                if (Modifier.isAbstract(m.getModifiers())) return Optional.empty();
                m.setAccessible(true);
                return Optional.of(m);
            } catch (NoSuchMethodException | RuntimeException e) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** Calls {@code method} on the receiver, rethrowing what it throws unchanged. */
    public static Object invoke(Method method, Object receiver, Object... args) {
        try {
            return method.invoke(receiver, args);
        } catch (InvocationTargetException e) {
            throw OwnLegacyMethods.<RuntimeException>sneaky(e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> T sneaky(Throwable t) throws T {
        throw (T) t;
    }
}
